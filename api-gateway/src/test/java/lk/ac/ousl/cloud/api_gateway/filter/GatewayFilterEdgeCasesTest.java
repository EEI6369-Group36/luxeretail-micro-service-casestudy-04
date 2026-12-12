package lk.ac.ousl.cloud.api_gateway.filter;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.InetSocketAddress;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class GatewayFilterEdgeCasesTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-12T10:00:00Z"), ZoneOffset.UTC);
    private final GatewayFilterChain passThrough = exchange -> Mono.empty();

    private String forwardedCorrelationId(MockServerHttpRequest request, MockServerWebExchange exchange) {
        AtomicReference<ServerWebExchange> seen = new AtomicReference<>();
        new CorrelationIdFilter().filter(exchange, next -> {
            seen.set(next);
            return Mono.empty();
        }).block();
        return seen.get().getRequest().getHeaders().getFirst(CorrelationIdFilter.HEADER);
    }

    @Test
    void keepsTheCallersCorrelationId() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/products")
                .header(CorrelationIdFilter.HEADER, "abc-123").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        assertThat(forwardedCorrelationId(request, exchange)).isEqualTo("abc-123");
        assertThat(exchange.getResponse().getHeaders().getFirst(CorrelationIdFilter.HEADER)).isEqualTo("abc-123");
    }

    @Test
    void createsACorrelationIdWhenMissingOrBlank() {
        MockServerHttpRequest missing = MockServerHttpRequest.get("/api/products").build();
        MockServerHttpRequest blank = MockServerHttpRequest.get("/api/products")
                .header(CorrelationIdFilter.HEADER, "  ").build();

        assertThat(forwardedCorrelationId(missing, MockServerWebExchange.from(missing))).isNotBlank();
        assertThat(forwardedCorrelationId(blank, MockServerWebExchange.from(blank))).isNotBlank();
    }

    @Test
    void withoutForwardedHeaderTheSocketAddressIsLimited() {
        FlashSaleRateLimitFilter filter = new FlashSaleRateLimitFilter(1, clock);
        HttpStatus[] status = new HttpStatus[2];
        for (int i = 0; i < 2; i++) {
            MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.post("/api/orders")
                    .remoteAddress(new InetSocketAddress("10.1.1.1", 5000)).build());
            filter.filter(exchange, passThrough).block();
            status[i] = (HttpStatus) exchange.getResponse().getStatusCode();
        }

        assertThat(status[0]).isNull();
        assertThat(status[1]).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    }

    @Test
    void unknownClientsShareOneLimit() {
        FlashSaleRateLimitFilter filter = new FlashSaleRateLimitFilter(1, clock);
        MockServerWebExchange first = MockServerWebExchange.from(MockServerHttpRequest.post("/api/orders").build());
        MockServerWebExchange second = MockServerWebExchange.from(MockServerHttpRequest.post("/api/orders").build());

        filter.filter(first, passThrough).block();
        filter.filter(second, passThrough).block();

        assertThat(second.getResponse().getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    }
}
