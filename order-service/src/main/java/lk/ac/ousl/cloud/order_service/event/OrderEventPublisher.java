package lk.ac.ousl.cloud.order_service.event;

import lk.ac.ousl.cloud.order_service.model.CustomerOrder;

/**
 * Publishes "order confirmed" for background work (email, fulfilment).
 * Local: logs the event. Azure design: sends it to an Azure Service Bus queue
 * that the Async Worker consumes.
 */
public interface OrderEventPublisher {

    void orderConfirmed(CustomerOrder order);
}
