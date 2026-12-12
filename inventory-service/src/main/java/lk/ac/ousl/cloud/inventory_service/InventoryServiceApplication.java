package lk.ac.ousl.cloud.inventory_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;

/**
 * Stage 3 - Inventory Service.
 * Owns stock levels and reservations. Its main job during a flash sale:
 * never sell more items than exist (no overselling).
 */
@SpringBootApplication
@EnableScheduling
public class InventoryServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(InventoryServiceApplication.class, args);
    }

    /** Injected clock so tests can control "now". */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
