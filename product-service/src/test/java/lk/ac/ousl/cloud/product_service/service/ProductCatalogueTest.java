package lk.ac.ousl.cloud.product_service.service;

import lk.ac.ousl.cloud.product_service.dto.ProductRequest;
import lk.ac.ousl.cloud.product_service.dto.ProductResponse;
import lk.ac.ousl.cloud.product_service.exception.ProductNotFoundException;
import lk.ac.ousl.cloud.product_service.model.Product;
import lk.ac.ousl.cloud.product_service.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Create, update and lookup paths of the catalogue. */
@ExtendWith(MockitoExtension.class)
class ProductCatalogueTest {

    @Mock
    private ProductRepository repository;

    @InjectMocks
    private ProductService service;

    private static Product watch() {
        return new Product("SKU-1", "Watch", "Old", "watches", new BigDecimal("10.00"), "/a.jpg");
    }

    private static ProductRequest request(String name, String price) {
        return new ProductRequest("SKU-1", name, "New", "bags", new BigDecimal(price), "/b.jpg");
    }

    @Test
    void createSavesANewProduct() {
        when(repository.save(any(Product.class))).thenAnswer(call -> call.getArgument(0));

        ProductResponse response = service.create(request("Tote", "20.00"));

        assertThat(response.name()).isEqualTo("Tote");
        assertThat(response.price()).isEqualByComparingTo("20.00");
    }

    @Test
    void updateChangesEveryEditableField() {
        Product product = watch();
        when(repository.findById(1L)).thenReturn(Optional.of(product));

        service.update(1L, request("Better watch", "15.50"));

        assertThat(product.getName()).isEqualTo("Better watch");
        assertThat(product.getDescription()).isEqualTo("New");
        assertThat(product.getCategory()).isEqualTo("bags");
        assertThat(product.getPrice()).isEqualByComparingTo("15.50");
        assertThat(product.getImageUrl()).isEqualTo("/b.jpg");
        assertThat(product.getSku()).isEqualTo("SKU-1");
    }

    @Test
    void getBySkuReturnsTheProduct() {
        when(repository.findBySku("SKU-1")).thenReturn(Optional.of(watch()));

        assertThat(service.getBySku("SKU-1").price()).isEqualByComparingTo("10.00");
    }

    @Test
    void getBySkuRejectsUnknownSku() {
        when(repository.findBySku("NOPE")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getBySku("NOPE")).isInstanceOf(ProductNotFoundException.class);
    }

    @Test
    void listFiltersByCategory() {
        when(repository.findByCategoryIgnoreCase(eq("watches"), any(Pageable.class))).thenReturn(Page.empty());

        service.list("watches", -1, 0);

        verify(repository).findByCategoryIgnoreCase(eq("watches"), any(Pageable.class));
    }
}
