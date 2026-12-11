package lk.ac.ousl.cloud.api_gateway.filter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.InetSocketAddress;
import java.time.Clock;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Flash-sale throttling: each client may send at most N checkout requests per second.
 * Extra requests get 429 Too Many Requests before they reach Order Service.
 * This stops bots from flooding checkout and protects the database.
 *
 * Simple in-memory fixed window - correct for one gateway instance. With several instances
 * a shared store (Redis) is needed; on Azure, API Management's rate-limit policy does this.
 */
@Component
public class FlashSaleRateLimitFilter implements GlobalFilter, Ordered {

    private static final int MAX_TRACKED_CLIENTS = 10_000;

    private final int limitPerSecond;
    private final Clock clock;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    private record Window(long second, AtomicInteger count) {
    }

    public FlashSaleRateLimitFilter(@Value("${gateway.rate-limit.orders-per-second:5}") int limitPerSecond,
                                    Clock clock) {
        this.limitPerSecond = limitPerSecond;
        this.clock = clock;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        if (!isCheckout(request)) {
            return chain.filter(exchange);
        }

        long currentSecond = clock.millis() / 1000;
        if (windows.size() > MAX_TRACKED_CLIENTS) {
            windows.entrySet().removeIf(entry -> entry.getValue().second() < currentSecond);
        }

        Window window = windows.compute(clientKey(request), (key, old) ->
                (old == null || old.second() != currentSecond) ? new Window(currentSecond, new AtomicInteger()) : old);

        if (window.count().incrementAndGet() > limitPerSecond) {
            exchange.getResponse().setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
            exchange.getResponse().getHeaders().set("Retry-After", "1");
            return exchange.getResponse().setComplete();
        }
        return chain.filter(exchange);
    }

    private static boolean isCheckout(ServerHttpRequest request) {
        return HttpMethod.POST.equals(request.getMethod())
                && request.getPath().value().startsWith("/api/orders");
    }

    /** Client IP: first X-Forwarded-For entry (set by Front Door / load balancers), else the socket address. */
    private static String clientKey(ServerHttpRequest request) {
        String forwarded = request.getHeaders().getFirst("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        InetSocketAddress remote = request.getRemoteAddress();
        return (remote != null && remote.getAddress() != null) ? remote.getAddress().getHostAddress() : "unknown";
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;   // after the correlation id, before routing
    }
}
