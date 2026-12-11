package lk.ac.ousl.cloud.order_service.controller;

import jakarta.validation.Valid;
import lk.ac.ousl.cloud.order_service.dto.OrderResponse;
import lk.ac.ousl.cloud.order_service.dto.PlaceOrderRequest;
import lk.ac.ousl.cloud.order_service.service.OrderService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    /** POST /api/orders - checkout */
    @PostMapping
    public ResponseEntity<OrderResponse> placeOrder(@Valid @RequestBody PlaceOrderRequest request) {
        OrderResponse order = service.placeOrder(request);
        return ResponseEntity.created(URI.create("/api/orders/" + order.orderRef())).body(order);
    }

    /** GET /api/orders/{orderRef} - order status */
    @GetMapping("/{orderRef}")
    public OrderResponse get(@PathVariable String orderRef) {
        return service.getOrder(orderRef);
    }

    /** GET /api/orders - latest 50 orders (admin) */
    @GetMapping
    public List<OrderResponse> recent() {
        return service.recentOrders();
    }
}
