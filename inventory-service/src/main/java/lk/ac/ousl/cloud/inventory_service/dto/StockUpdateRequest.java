package lk.ac.ousl.cloud.inventory_service.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Body for PUT /api/inventory/{sku} - admin sets the sellable quantity. */
public record StockUpdateRequest(
        @NotNull(message = "availableQuantity is required")
        @Min(value = 0, message = "availableQuantity cannot be negative")
        Integer availableQuantity
) {
}
