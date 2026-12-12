package lk.ac.ousl.cloud.api_gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.time.Clock;

/**
 * Stage 5 - API Gateway.
 * The single public entry point (port 8080). It routes each request to the right
 * microservice, hides internal endpoints, rate-limits checkout and tags every request
 * with a correlation id. On Azure, Azure API Management plays this role.
 */
@SpringBootApplication
public class ApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
