package lk.ac.ousl.cloud.order_service.controller;

import lk.ac.ousl.cloud.order_service.dto.PlaceOrderRequest;
import lk.ac.ousl.cloud.order_service.exception.GlobalExceptionHandler;
import lk.ac.ousl.cloud.order_service.exception.OrderRejectedException;
import lk.ac.ousl.cloud.order_service.exception.OutOfStockException;
import lk.ac.ousl.cloud.order_service.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class OrderControllerTest {

    private OrderService service;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        service = mock(OrderService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new OrderController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void invalidEmailAndEmptyItemsReturn400() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerEmail": "not-an-email", "items": []}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.customerEmail").exists())
                .andExpect(jsonPath("$.errors.items").exists());
    }

    @Test
    void soldOutReturns409WithOrderRef() throws Exception {
        when(service.placeOrder(any(PlaceOrderRequest.class)))
                .thenThrow(new OrderRejectedException("ORD-1234ABCD", new OutOfStockException("LX-WATCH-001")));

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerEmail": "buyer@luxeretail.lk",
                                 "items": [{"sku": "LX-WATCH-001", "quantity": 1}]}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.orderRef").value("ORD-1234ABCD"));
    }
}
