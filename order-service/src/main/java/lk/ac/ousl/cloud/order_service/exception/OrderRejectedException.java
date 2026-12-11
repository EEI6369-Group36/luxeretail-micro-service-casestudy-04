package lk.ac.ousl.cloud.order_service.exception;

import org.springframework.http.HttpStatus;

/** Checkout failed after it started. The order was saved as REJECTED and reserved stock was released. */
public class OrderRejectedException extends RuntimeException {

    private final String orderRef;
    private final HttpStatus status;

    public OrderRejectedException(String orderRef, RuntimeException cause) {
        super(cause.getMessage(), cause);
        this.orderRef = orderRef;
        this.status = statusFor(cause);
    }

    private static HttpStatus statusFor(RuntimeException cause) {
        if (cause instanceof OutOfStockException) {
            return HttpStatus.CONFLICT;                 // 409 sold out
        }
        if (cause instanceof PaymentDeclinedException) {
            return HttpStatus.PAYMENT_REQUIRED;         // 402 payment failed
        }
        return HttpStatus.SERVICE_UNAVAILABLE;          // 503 a service was down
    }

    public String getOrderRef() { return orderRef; }
    public HttpStatus getStatus() { return status; }
}
