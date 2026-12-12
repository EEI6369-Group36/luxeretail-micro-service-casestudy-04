package lk.ac.ousl.cloud.inventory_service.config;

import lk.ac.ousl.cloud.inventory_service.model.InventoryItem;
import lk.ac.ousl.cloud.inventory_service.repository.InventoryRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.util.List;

/** Stock for the same SKUs that Product Service seeds. LX-WATCH-001 is the scarce flash-sale item. */
@Configuration
@Profile({"dev", "seed"})
public class DataSeeder {

    @Bean
    CommandLineRunner seedInventory(InventoryRepository repository) {
        return args -> {
            if (repository.count() > 0) {
                return;
            }
            repository.saveAll(List.of(
                    new InventoryItem("LX-WATCH-001", 5),
                    new InventoryItem("LX-WATCH-002", 50),
                    new InventoryItem("LX-BAG-001", 20),
                    new InventoryItem("LX-BAG-002", 30),
                    new InventoryItem("LX-SHOE-001", 40),
                    new InventoryItem("LX-SUNG-001", 100)
            ));
        };
    }
}
