package lk.ac.ousl.cloud.inventory_service.exception;

public class SkuNotFoundException extends RuntimeException {

    public SkuNotFoundException(String sku) {
        super("No inventory record for SKU " + sku);
    }
}
