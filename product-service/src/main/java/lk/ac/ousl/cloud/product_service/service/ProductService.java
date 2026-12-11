package lk.ac.ousl.cloud.product_service.service;

import lk.ac.ousl.cloud.product_service.dto.PagedResponse;
import lk.ac.ousl.cloud.product_service.dto.ProductRequest;
import lk.ac.ousl.cloud.product_service.dto.ProductResponse;
import lk.ac.ousl.cloud.product_service.exception.DuplicateSkuException;
import lk.ac.ousl.cloud.product_service.exception.ProductNotFoundException;
import lk.ac.ousl.cloud.product_service.model.Product;
import lk.ac.ousl.cloud.product_service.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProductService {

    static final int MAX_PAGE_SIZE = 100;

    private final ProductRepository repository;

    public ProductService(ProductRepository repository) {
        this.repository = repository;
    }

    public PagedResponse<ProductResponse> list(String category, int page, int size) {
        // Clamp paging so one request cannot ask for the whole catalogue during a flash sale
        Pageable pageable = PageRequest.of(Math.max(page, 0),
                Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by("name"));

        Page<Product> result = (category == null || category.isBlank())
                ? repository.findAll(pageable)
                : repository.findByCategoryIgnoreCase(category, pageable);

        return PagedResponse.from(result.map(ProductResponse::from));
    }

    public ProductResponse get(Long id) {
        return ProductResponse.from(find(id));
    }

    /** Used by Order Service to get the trusted price for a SKU. */
    public ProductResponse getBySku(String sku) {
        return repository.findBySku(sku)
                .map(ProductResponse::from)
                .orElseThrow(() -> new ProductNotFoundException(sku));
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        if (repository.existsBySku(request.sku())) {
            throw new DuplicateSkuException(request.sku());
        }
        Product product = new Product(request.sku(), request.name(), request.description(),
                request.category(), request.price(), request.imageUrl());
        return ProductResponse.from(repository.save(product));
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        // SKU is the shared business key, so it is not changed here
        Product product = find(id);
        product.setName(request.name());
        product.setDescription(request.description());
        product.setCategory(request.category());
        product.setPrice(request.price());
        product.setImageUrl(request.imageUrl());
        return ProductResponse.from(product);
    }

    private Product find(Long id) {
        return repository.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
    }
}
