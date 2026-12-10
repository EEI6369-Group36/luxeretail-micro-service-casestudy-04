package lk.ac.ousl.cloud.product_service.controller;

import lk.ac.ousl.cloud.product_service.dto.ProductResponse;
import lk.ac.ousl.cloud.product_service.exception.GlobalExceptionHandler;
import lk.ac.ousl.cloud.product_service.exception.ProductNotFoundException;
import lk.ac.ousl.cloud.product_service.service.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Web-layer test: real controller + error handler, mocked service. */
class ProductControllerTest {

    private ProductService service;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        service = mock(ProductService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new ProductController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void getExistingProductReturns200() throws Exception {
        when(service.get(1L)).thenReturn(new ProductResponse(1L, "LX-WATCH-001", "Luxe Chrono Watch",
                "Steel", "watches", new BigDecimal("249.99"), null));

        mockMvc.perform(get("/api/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sku").value("LX-WATCH-001"))
                .andExpect(jsonPath("$.name").value("Luxe Chrono Watch"));
    }

    @Test
    void getBySkuReturnsProduct() throws Exception {
        when(service.getBySku("LX-BAG-001")).thenReturn(new ProductResponse(3L, "LX-BAG-001", "Signature Tote Bag",
                "Leather", "bags", new BigDecimal("399.50"), null));

        mockMvc.perform(get("/api/products/by-sku/LX-BAG-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(399.50));
    }

    @Test
    void getMissingProductReturns404() throws Exception {
        when(service.get(99L)).thenThrow(new ProductNotFoundException(99L));

        mockMvc.perform(get("/api/products/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void createWithInvalidBodyReturns400() throws Exception {
        String invalidJson = """
                {"sku": "", "name": "", "category": "watches", "price": 0}
                """;

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.sku").exists())
                .andExpect(jsonPath("$.errors.price").exists());
    }
}
