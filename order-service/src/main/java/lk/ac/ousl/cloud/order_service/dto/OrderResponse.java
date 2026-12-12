package lk.ac.ousl.cloud.order_service.dto;

import lk.ac.ousl.cloud.order_service.model.CustomerOrder;
import lk.ac.ousl.cloud.order_service.model.OrderItem;
import lk.ac.ousl.cloud.order_service.model.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
        String orderRef,
        String customerEmail,
        OrderStatus status,
        BigDecimal totalAmount,
        String failureReason,
        Instant createdAt,
        List<Line> items
) {
    public record Line(String sku, String productName, BigDecimal unitPrice, int quantity, BigDecimal lineTotal) {
        static Line from(OrderItem item) {
            return new Line(item.getSku(), item.getProductName(), item.getUnitPrice(),
                    item.getQuantity(), item.lineTotal());
        }
    }

    public static OrderResponse from(CustomerOrder order) {
        return new OrderResponse(order.getOrderRef(), order.getCustomerEmail(), order.getStatus(),
                order.getTotalAmount(), order.getFailureReason(), order.getCreatedAt(),
                order.getItems().stream().map(Line::from).toList());
    }
}
