package lk.ac.ousl.cloud.order_service.exception;

public class UnknownProductException extends RuntimeException {

    public UnknownProductException(String sku) {
        super("Unknown product SKU " + sku);
    }
}
