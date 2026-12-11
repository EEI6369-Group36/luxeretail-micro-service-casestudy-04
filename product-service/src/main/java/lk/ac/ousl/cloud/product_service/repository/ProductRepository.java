package lk.ac.ousl.cloud.product_service.repository;

import lk.ac.ousl.cloud.product_service.model.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    Page<Product> findByCategoryIgnoreCase(String category, Pageable pageable);

    boolean existsBySku(String sku);

    Optional<Product> findBySku(String sku);
}
