package lk.ac.ousl.cloud.order_service.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

/**
 * HTTP client used to call Product and Inventory services.
 * - With Eureka (local): @LoadBalanced lets us call "http://inventory-service" by name,
 *   and spreads calls over all running copies.
 * - Without Eureka (Azure Container Apps): a plain client; the platform's internal DNS
 *   resolves the service URL.
 */
@Configuration
public class RestClientConfig {

    @Bean
    @LoadBalanced
    @ConditionalOnProperty(name = "eureka.client.enabled", havingValue = "true", matchIfMissing = true)
    RestClient.Builder loadBalancedRestClientBuilder(
            @Value("${clients.connect-timeout-ms:2000}") long connectTimeoutMs,
            @Value("${clients.read-timeout-ms:3000}") long readTimeoutMs) {
        return RestClient.builder().requestFactory(requestFactory(connectTimeoutMs, readTimeoutMs));
    }

    @Bean
    @ConditionalOnProperty(name = "eureka.client.enabled", havingValue = "false")
    RestClient.Builder plainRestClientBuilder(
            @Value("${clients.connect-timeout-ms:2000}") long connectTimeoutMs,
            @Value("${clients.read-timeout-ms:3000}") long readTimeoutMs) {
        return RestClient.builder().requestFactory(requestFactory(connectTimeoutMs, readTimeoutMs));
    }

    private static SimpleClientHttpRequestFactory requestFactory(long connectTimeoutMs, long readTimeoutMs) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(connectTimeoutMs));
        factory.setReadTimeout(Duration.ofMillis(readTimeoutMs));
        return factory;
    }
}
