package lk.ac.ousl.cloud.order_service.exception;

public class PaymentDeclinedException extends RuntimeException {

    public PaymentDeclinedException(String orderRef) {
        super("Payment declined for " + orderRef);
    }
}
