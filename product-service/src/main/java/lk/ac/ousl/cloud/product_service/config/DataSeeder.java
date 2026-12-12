package lk.ac.ousl.cloud.product_service.config;

import lk.ac.ousl.cloud.product_service.model.Product;
import lk.ac.ousl.cloud.product_service.repository.ProductRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.math.BigDecimal;
import java.util.List;

/** Sample flash-sale catalogue, loaded only in the dev profile. */
@Configuration
@Profile({"dev", "seed"})
public class DataSeeder {

    @Bean
    CommandLineRunner seedProducts(ProductRepository repository) {
        return args -> {
            if (repository.count() > 0) {
                return;
            }
            repository.saveAll(List.of(
                    new Product("LX-WATCH-001", "Luxe Chrono Watch", "Stainless steel chronograph",
                            "watches", new BigDecimal("249.99"), "/images/lx-watch-001.jpg"),
                    new Product("LX-WATCH-002", "Luxe Slim Watch", "Minimal leather-strap watch",
                            "watches", new BigDecimal("179.00"), "/images/lx-watch-002.jpg"),
                    new Product("LX-BAG-001", "Signature Tote Bag", "Full-grain leather tote",
                            "bags", new BigDecimal("399.50"), "/images/lx-bag-001.jpg"),
                    new Product("LX-BAG-002", "Travel Duffel", "Weekend duffel bag",
                            "bags", new BigDecimal("289.00"), "/images/lx-bag-002.jpg"),
                    new Product("LX-SHOE-001", "Classic Loafers", "Hand-stitched loafers",
                            "shoes", new BigDecimal("219.99"), "/images/lx-shoe-001.jpg"),
                    new Product("LX-SUNG-001", "Aviator Sunglasses", "Polarised aviators",
                            "accessories", new BigDecimal("129.00"), "/images/lx-sung-001.jpg")
            ));
        };
    }
}
