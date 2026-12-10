package lk.ac.ousl.cloud.inventory_service.dto;

import lk.ac.ousl.cloud.inventory_service.model.InventoryItem;

public record StockResponse(
        String sku,
        int availableQuantity,
        int reservedQuantity,
        boolean inStock
) {
    public static StockResponse from(InventoryItem item) {
        return new StockResponse(item.getSku(), item.getAvailableQuantity(),
                item.getReservedQuantity(), item.getAvailableQuantity() > 0);
    }
}
