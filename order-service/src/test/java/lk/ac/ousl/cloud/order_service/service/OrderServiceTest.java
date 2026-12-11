package lk.ac.ousl.cloud.order_service.service;

import lk.ac.ousl.cloud.order_service.client.InventoryClient;
import lk.ac.ousl.cloud.order_service.client.ProductClient;
import lk.ac.ousl.cloud.order_service.client.ProductInfo;
import lk.ac.ousl.cloud.order_service.client.ReservationInfo;
import lk.ac.ousl.cloud.order_service.dto.OrderItemRequest;
import lk.ac.ousl.cloud.order_service.dto.OrderResponse;
import lk.ac.ousl.cloud.order_service.dto.PlaceOrderRequest;
import lk.ac.ousl.cloud.order_service.event.OrderEventPublisher;
import lk.ac.ousl.cloud.order_service.exception.InvalidOrderException;
import lk.ac.ousl.cloud.order_service.exception.OrderRejectedException;
import lk.ac.ousl.cloud.order_service.exception.OutOfStockException;
import lk.ac.ousl.cloud.order_service.exception.PaymentDeclinedException;
import lk.ac.ousl.cloud.order_service.model.CustomerOrder;
import lk.ac.ousl.cloud.order_service.model.OrderStatus;
import lk.ac.ousl.cloud.order_service.payment.PaymentGateway;
import lk.ac.ousl.cloud.order_service.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock private ProductClient productClient;
    @Mock private InventoryClient inventoryClient;
    @Mock private PaymentGateway paymentGateway;
    @Mock private OrderRepository orderRepository;
    @Mock private OrderEventPublisher eventPublisher;

    private OrderService service;

    @BeforeEach
    void setUp() {
        service = new OrderService(productClient, inventoryClient, paymentGateway, orderRepository,
                eventPublisher, Clock.fixed(Instant.parse("2026-12-12T10:00:00Z"), ZoneOffset.UTC));
    }

    private static ProductInfo product(String sku, String price) {
        return new ProductInfo(1L, sku, "Product " + sku, null, "test", new BigDecimal(price), null);
    }

    private static ReservationInfo reservation(String id, String sku, int qty) {
        return new ReservationInfo(id, sku, qty, "ORD-X", "RESERVED");
    }

    @Test
    void happyPathReservesPaysConfirmsAndPublishes() {
        when(productClient.getBySku("A")).thenReturn(product("A", "100.00"));
        when(productClient.getBySku("B")).thenReturn(product("B", "50.00"));
        when(inventoryClient.reserve(eq("A"), eq(2), anyString())).thenReturn(reservation("r-a", "A", 2));
        when(inventoryClient.reserve(eq("B"), eq(1), anyString())).thenReturn(reservation("r-b", "B", 1));
        when(orderRepository.save(any(CustomerOrder.class))).thenAnswer(call -> call.getArgument(0));

        OrderResponse order = service.placeOrder(new PlaceOrderRequest("buyer@luxeretail.lk",
                List.of(new OrderItemRequest("A", 2), new OrderItemRequest("B", 1))));

        assertThat(order.status()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(order.totalAmount()).isEqualByComparingTo("250.00");
        verify(inventoryClient).confirm("r-a");
        verify(inventoryClient).confirm("r-b");
        verify(eventPublisher).orderConfirmed(any(CustomerOrder.class));
    }

    @Test
    void soldOutSecondLineReleasesFirstReservation() {
        when(productClient.getBySku("A")).thenReturn(product("A", "100.00"));
        when(productClient.getBySku("B")).thenReturn(product("B", "50.00"));
        when(inventoryClient.reserve(eq("A"), eq(1), anyString())).thenReturn(reservation("r-a", "A", 1));
        when(inventoryClient.reserve(eq("B"), eq(1), anyString())).thenThrow(new OutOfStockException("B"));

        assertThatThrownBy(() -> service.placeOrder(new PlaceOrderRequest("buyer@luxeretail.lk",
                List.of(new OrderItemRequest("A", 1), new OrderItemRequest("B", 1)))))
                .isInstanceOf(OrderRejectedException.class)
                .satisfies(e -> assertThat(((OrderRejectedException) e).getStatus()).isEqualTo(HttpStatus.CONFLICT));

        verify(inventoryClient).release("r-a");                 // compensation
        verify(inventoryClient, never()).confirm(anyString());
        ArgumentCaptor<CustomerOrder> saved = ArgumentCaptor.forClass(CustomerOrder.class);
        verify(orderRepository).save(saved.capture());
        assertThat(saved.getValue().getStatus()).isEqualTo(OrderStatus.REJECTED);
    }

    @Test
    void declinedPaymentReleasesAllReservations() {
        when(productClient.getBySku("A")).thenReturn(product("A", "100.00"));
        when(inventoryClient.reserve(eq("A"), eq(1), anyString())).thenReturn(reservation("r-a", "A", 1));
        doThrow(new PaymentDeclinedException("ORD-X"))
                .when(paymentGateway).charge(anyString(), eq("declined@luxeretail.lk"), any());

        assertThatThrownBy(() -> service.placeOrder(new PlaceOrderRequest("declined@luxeretail.lk",
                List.of(new OrderItemRequest("A", 1)))))
                .isInstanceOf(OrderRejectedException.class)
                .satisfies(e -> assertThat(((OrderRejectedException) e).getStatus())
                        .isEqualTo(HttpStatus.PAYMENT_REQUIRED));

        verify(inventoryClient).release("r-a");
        verify(eventPublisher, never()).orderConfirmed(any());
    }

    @Test
    void duplicateSkuLinesAreRejectedBeforeAnyCall() {
        assertThatThrownBy(() -> service.placeOrder(new PlaceOrderRequest("buyer@luxeretail.lk",
                List.of(new OrderItemRequest("A", 1), new OrderItemRequest("A", 2)))))
                .isInstanceOf(InvalidOrderException.class);

        verifyNoInteractions(productClient, inventoryClient, paymentGateway);
    }
}
