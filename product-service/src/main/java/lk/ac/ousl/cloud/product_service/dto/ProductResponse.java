package lk.ac.ousl.cloud.product_service.dto;

import lk.ac.ousl.cloud.product_service.model.Product;

import java.math.BigDecimal;

/** What the API returns. Keeps the JPA entity hidden from clients. */
public record ProductResponse(
        Long id,
        String sku,
        String name,
        String description,
        String category,
        BigDecimal price,
        String imageUrl
) {
    public static ProductResponse from(Product p) {
        return new ProductResponse(p.getId(), p.getSku(), p.getName(), p.getDescription(),
                p.getCategory(), p.getPrice(), p.getImageUrl());
    }
}
