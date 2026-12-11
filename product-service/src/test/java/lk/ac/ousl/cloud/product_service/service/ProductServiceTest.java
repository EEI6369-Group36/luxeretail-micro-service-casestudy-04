package lk.ac.ousl.cloud.product_service.service;

import lk.ac.ousl.cloud.product_service.dto.ProductRequest;
import lk.ac.ousl.cloud.product_service.exception.DuplicateSkuException;
import lk.ac.ousl.cloud.product_service.exception.ProductNotFoundException;
import lk.ac.ousl.cloud.product_service.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository repository;

    @InjectMocks
    private ProductService service;

    @Test
    void getUnknownProductThrowsNotFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(99L))
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void createWithExistingSkuIsRejected() {
        ProductRequest request = new ProductRequest("LX-WATCH-001", "Watch", null,
                "watches", new BigDecimal("10.00"), null);
        when(repository.existsBySku("LX-WATCH-001")).thenReturn(true);

        assertThatThrownBy(() -> service.create(request)).isInstanceOf(DuplicateSkuException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void listClampsPageSizeToMaximum() {
        when(repository.findAll(any(Pageable.class))).thenReturn(Page.empty());

        service.list(null, 0, 10_000);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).findAll(captor.capture());
        assertThat(captor.getValue().getPageSize()).isEqualTo(ProductService.MAX_PAGE_SIZE);
    }
}
