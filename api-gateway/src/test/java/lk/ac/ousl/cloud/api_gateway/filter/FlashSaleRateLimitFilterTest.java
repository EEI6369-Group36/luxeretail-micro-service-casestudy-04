package lk.ac.ousl.cloud.api_gateway.filter;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class FlashSaleRateLimitFilterTest {

    private final Clock sameSecond = Clock.fixed(Instant.parse("2026-12-12T10:00:00Z"), ZoneOffset.UTC);
    private final FlashSaleRateLimitFilter filter = new FlashSaleRateLimitFilter(3, sameSecond);
    private final GatewayFilterChain passThrough = exchange -> Mono.empty();

    private HttpStatus checkout(String clientIp) {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/orders").header("X-Forwarded-For", clientIp).build());
        filter.filter(exchange, passThrough).block();
        return (HttpStatus) exchange.getResponse().getStatusCode();
    }

    @Test
    void fourthCheckoutInTheSameSecondIsRejectedWith429() {
        assertThat(checkout("10.0.0.1")).isNull();
        assertThat(checkout("10.0.0.1")).isNull();
        assertThat(checkout("10.0.0.1")).isNull();
        assertThat(checkout("10.0.0.1")).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    }

    @Test
    void eachClientHasItsOwnLimit() {
        for (int i = 0; i < 3; i++) {
            checkout("10.0.0.1");
        }
        assertThat(checkout("10.0.0.2")).isNull();
    }

    @Test
    void browsingIsNotLimited() {
        for (int i = 0; i < 20; i++) {
            MockServerWebExchange exchange = MockServerWebExchange.from(
                    MockServerHttpRequest.get("/api/products").header("X-Forwarded-For", "10.0.0.1").build());
            filter.filter(exchange, passThrough).block();
            assertThat(exchange.getResponse().getStatusCode()).isNull();
        }
    }
}
