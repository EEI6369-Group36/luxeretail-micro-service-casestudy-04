package lk.ac.ousl.cloud.order_service.event;

import lk.ac.ousl.cloud.order_service.model.CustomerOrder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class LoggingOrderEventPublisher implements OrderEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(LoggingOrderEventPublisher.class);

    @Override
    public void orderConfirmed(CustomerOrder order) {
        log.info("EVENT order.confirmed orderRef={} customer={} total={} (Azure: sent to Service Bus queue 'order-events')",
                order.getOrderRef(), order.getCustomerEmail(), order.getTotalAmount());
    }
}
