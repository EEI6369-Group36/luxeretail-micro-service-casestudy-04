package lk.ac.ousl.cloud.order_service.payment;

import lk.ac.ousl.cloud.order_service.exception.PaymentDeclinedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Demo payment provider - no real money.
 * Any customer email starting with "declined" is refused, so the team can
 * demonstrate the compensation (stock release) path in the viva.
 */
@Component
public class FakePaymentGateway implements PaymentGateway {

    private static final Logger log = LoggerFactory.getLogger(FakePaymentGateway.class);

    @Override
    public void charge(String orderRef, String customerEmail, BigDecimal amount) {
        if (customerEmail.toLowerCase().startsWith("declined")) {
            log.info("Payment DECLINED for {} ({})", orderRef, amount);
            throw new PaymentDeclinedException(orderRef);
        }
        log.info("Payment approved for {} ({})", orderRef, amount);
    }
}
