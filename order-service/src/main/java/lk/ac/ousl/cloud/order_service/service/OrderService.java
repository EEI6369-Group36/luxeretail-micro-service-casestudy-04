package lk.ac.ousl.cloud.order_service.service;

import lk.ac.ousl.cloud.order_service.client.InventoryClient;
import lk.ac.ousl.cloud.order_service.client.ProductClient;
import lk.ac.ousl.cloud.order_service.client.ProductInfo;
import lk.ac.ousl.cloud.order_service.client.ReservationInfo;
import lk.ac.ousl.cloud.order_service.dto.OrderItemRequest;
import lk.ac.ousl.cloud.order_service.dto.OrderResponse;
import lk.ac.ousl.cloud.order_service.dto.PlaceOrderRequest;
import lk.ac.ousl.cloud.order_service.event.OrderEventPublisher;
import lk.ac.ousl.cloud.order_service.exception.DownstreamServiceException;
import lk.ac.ousl.cloud.order_service.exception.InvalidOrderException;
import lk.ac.ousl.cloud.order_service.exception.OrderNotFoundException;
import lk.ac.ousl.cloud.order_service.exception.OrderRejectedException;
import lk.ac.ousl.cloud.order_service.exception.OutOfStockException;
import lk.ac.ousl.cloud.order_service.exception.PaymentDeclinedException;
import lk.ac.ousl.cloud.order_service.model.CustomerOrder;
import lk.ac.ousl.cloud.order_service.model.OrderItem;
import lk.ac.ousl.cloud.order_service.payment.PaymentGateway;
import lk.ac.ousl.cloud.order_service.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Checkout orchestrator (Saga pattern).
 *
 *   1. Price lookup    -> Product Service   (trusted prices)
 *   2. Reserve stock   -> Inventory Service (one reservation per line)
 *   3. Take payment    -> Payment gateway
 *   4. Confirm stock   -> Inventory Service
 *   5. Save + publish "order confirmed" event
 *
 * If step 2 or 3 fails, every reservation already made is RELEASED (compensation)
 * and the order is saved as REJECTED. No database transaction is held open while
 * calling other services.
 */
@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);

    private final ProductClient productClient;
    private final InventoryClient inventoryClient;
    private final PaymentGateway paymentGateway;
    private final OrderRepository orderRepository;
    private final OrderEventPublisher eventPublisher;
    private final Clock clock;

    public OrderService(ProductClient productClient, InventoryClient inventoryClient,
                        PaymentGateway paymentGateway, OrderRepository orderRepository,
                        OrderEventPublisher eventPublisher, Clock clock) {
        this.productClient = productClient;
        this.inventoryClient = inventoryClient;
        this.paymentGateway = paymentGateway;
        this.orderRepository = orderRepository;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    public OrderResponse placeOrder(PlaceOrderRequest request) {
        rejectDuplicateSkus(request.items());

        String orderRef = "ORD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        CustomerOrder order = new CustomerOrder(orderRef, request.customerEmail(), clock.instant());

        // 1. Trusted prices from the catalogue
        for (OrderItemRequest line : request.items()) {
            ProductInfo product = productClient.getBySku(line.sku());
            order.addItem(new OrderItem(product.sku(), product.name(), product.price(), line.quantity()));
        }

        List<OrderItem> reservedLines = new ArrayList<>();
        try {
            // 2. Reserve stock for every line
            for (OrderItem line : order.getItems()) {
                ReservationInfo reservation = inventoryClient.reserve(line.getSku(), line.getQuantity(), orderRef);
                line.setReservationId(reservation.reservationId());
                reservedLines.add(line);
            }
            // 3. Payment
            paymentGateway.charge(orderRef, order.getCustomerEmail(), order.getTotalAmount());
        } catch (OutOfStockException | PaymentDeclinedException | DownstreamServiceException failure) {
            // Compensation: give back everything we reserved
            releaseAll(reservedLines);
            order.reject(failure.getMessage());
            orderRepository.save(order);
            log.info("Order {} REJECTED: {}", orderRef, failure.getMessage());
            throw new OrderRejectedException(orderRef, failure);
        }

        // 4. Held stock becomes sold
        for (OrderItem line : reservedLines) {
            inventoryClient.confirm(line.getReservationId());
        }

        // 5. Save and notify
        order.confirm();
        CustomerOrder saved = orderRepository.save(order);
        eventPublisher.orderConfirmed(saved);
        log.info("Order {} CONFIRMED, total {}", orderRef, saved.getTotalAmount());
        return OrderResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(String orderRef) {
        return orderRepository.findByOrderRef(orderRef)
                .map(OrderResponse::from)
                .orElseThrow(() -> new OrderNotFoundException(orderRef));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> recentOrders() {
        return orderRepository.findTop50ByOrderByCreatedAtDesc().stream()
                .map(OrderResponse::from)
                .toList();
    }

    private void releaseAll(List<OrderItem> reservedLines) {
        for (OrderItem line : reservedLines) {
            try {
                inventoryClient.release(line.getReservationId());
            } catch (DownstreamServiceException e) {
                // Not fatal: Inventory's expiry job returns the stock after the TTL anyway
                log.warn("Could not release reservation {} - it will expire automatically",
                        line.getReservationId());
            }
        }
    }

    private static void rejectDuplicateSkus(List<OrderItemRequest> items) {
        Set<String> seen = new HashSet<>();
        for (OrderItemRequest item : items) {
            if (!seen.add(item.sku())) {
                throw new InvalidOrderException("SKU " + item.sku() + " appears twice - combine it into one line");
            }
        }
    }
}
