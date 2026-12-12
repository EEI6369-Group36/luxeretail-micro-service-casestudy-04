package lk.ac.ousl.cloud.order_service.exception;

public class OutOfStockException extends RuntimeException {

    public OutOfStockException(String sku) {
        super("Not enough stock for " + sku);
    }
}
