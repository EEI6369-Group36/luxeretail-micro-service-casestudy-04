package lk.ac.ousl.cloud.order_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.time.Clock;

/**
 * Stage 4 - Order Service.
 * Runs the checkout: gets trusted prices from Product Service, reserves stock in
 * Inventory Service, takes payment, and confirms or compensates (Saga pattern).
 */
@SpringBootApplication
public class OrderServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrderServiceApplication.class, args);
    }

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
