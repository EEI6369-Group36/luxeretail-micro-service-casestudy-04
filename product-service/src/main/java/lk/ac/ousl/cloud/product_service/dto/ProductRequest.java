package lk.ac.ousl.cloud.product_service.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Body for POST /api/products and PUT /api/products/{id}. */
public record ProductRequest(
        @NotBlank(message = "sku is required")
        @Size(max = 64)
        String sku,

        @NotBlank(message = "name is required")
        @Size(max = 255)
        String name,

        @Size(max = 1000)
        String description,

        @NotBlank(message = "category is required")
        @Size(max = 64)
        String category,

        @NotNull(message = "price is required")
        @DecimalMin(value = "0.01", message = "price must be greater than 0")
        BigDecimal price,

        String imageUrl
) {
}
