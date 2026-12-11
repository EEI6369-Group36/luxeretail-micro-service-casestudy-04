package lk.ac.ousl.cloud.order_service.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Body for POST /api/orders. Note: no prices here - the customer cannot set the price.
 */
public record PlaceOrderRequest(
        @NotBlank(message = "customerEmail is required")
        @Email(message = "customerEmail must be a valid email")
        String customerEmail,

        @NotEmpty(message = "at least one item is required")
        @Size(max = 10, message = "maximum 10 lines per order")
        List<@Valid OrderItemRequest> items
) {
}
