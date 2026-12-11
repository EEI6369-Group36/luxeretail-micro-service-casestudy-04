package lk.ac.ousl.cloud.order_service.payment;

import java.math.BigDecimal;

/** Payment step of the checkout. A real system would call a card provider here. */
public interface PaymentGateway {

    /** @throws lk.ac.ousl.cloud.order_service.exception.PaymentDeclinedException if the payment fails */
    void charge(String orderRef, String customerEmail, BigDecimal amount);
}
