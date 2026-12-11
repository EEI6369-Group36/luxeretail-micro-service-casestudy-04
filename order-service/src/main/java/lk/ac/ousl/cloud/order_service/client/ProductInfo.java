package lk.ac.ousl.cloud.order_service.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

/** What Order Service needs from Product Service's response. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ProductInfo(
        Long id,
        String sku,
        String name,
        String description,
        String category,
        BigDecimal price,
        String imageUrl
) {
}
