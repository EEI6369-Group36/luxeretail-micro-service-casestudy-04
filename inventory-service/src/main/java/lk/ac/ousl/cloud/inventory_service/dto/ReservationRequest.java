package lk.ac.ousl.cloud.inventory_service.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body for POST /api/inventory/reservations. */
public record ReservationRequest(
        @NotBlank(message = "sku is required")
        @Size(max = 64)
        String sku,

        // Flash-sale fairness rule: one buyer cannot hold the whole stock
        @Min(value = 1, message = "quantity must be at least 1")
        @Max(value = 10, message = "maximum 10 units per order line")
        int quantity,

        @NotBlank(message = "orderRef is required")
        @Size(max = 64)
        String orderRef
) {
}
