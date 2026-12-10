package lk.ac.ousl.cloud.inventory_service.controller;

import lk.ac.ousl.cloud.inventory_service.dto.ReservationRequest;
import lk.ac.ousl.cloud.inventory_service.exception.GlobalExceptionHandler;
import lk.ac.ousl.cloud.inventory_service.exception.InsufficientStockException;
import lk.ac.ousl.cloud.inventory_service.exception.SkuNotFoundException;
import lk.ac.ousl.cloud.inventory_service.service.InventoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class InventoryControllerTest {

    private InventoryService service;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        service = mock(InventoryService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new InventoryController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void soldOutReturns409() throws Exception {
        when(service.reserve(any(ReservationRequest.class)))
                .thenThrow(new InsufficientStockException("LX-WATCH-001", 1));

        mockMvc.perform(post("/api/inventory/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku": "LX-WATCH-001", "quantity": 1, "orderRef": "order-1"}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void moreThanTenUnitsIsRejected() throws Exception {
        mockMvc.perform(post("/api/inventory/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sku": "LX-WATCH-001", "quantity": 50, "orderRef": "order-1"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.quantity").exists());
    }

    @Test
    void unknownSkuReturns404() throws Exception {
        when(service.getStock("NOPE")).thenThrow(new SkuNotFoundException("NOPE"));

        mockMvc.perform(get("/api/inventory/NOPE"))
                .andExpect(status().isNotFound());
    }
}
