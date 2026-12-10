package lk.ac.ousl.cloud.inventory_service.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Runs in the background. If a checkout crashes after reserving stock,
 * the stock is not lost forever - it comes back after the TTL.
 */
@Component
public class ReservationExpiryJob {

    private final InventoryService inventoryService;

    public ReservationExpiryJob(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @Scheduled(fixedDelayString = "${inventory.reservation.expiry-check-ms:30000}")
    public void expireReservations() {
        inventoryService.expireReservations();
    }
}
