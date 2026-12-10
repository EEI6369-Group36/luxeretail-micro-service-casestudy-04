package lk.ac.ousl.cloud.product_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Stage 2 - Product Service.
 * Owns the product catalogue (name, description, category, price).
 * Stock quantity is NOT here - that belongs to the Inventory Service.
 */
@SpringBootApplication
public class ProductServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ProductServiceApplication.class, args);
    }
}
