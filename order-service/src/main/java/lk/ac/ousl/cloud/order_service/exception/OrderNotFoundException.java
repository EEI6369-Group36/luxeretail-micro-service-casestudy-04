package lk.ac.ousl.cloud.order_service.exception;

public class OrderNotFoundException extends RuntimeException {

    public OrderNotFoundException(String orderRef) {
        super("Order " + orderRef + " not found");
    }
}
