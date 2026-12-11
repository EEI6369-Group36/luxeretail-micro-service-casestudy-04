package lk.ac.ousl.cloud.product_service.controller;

import jakarta.validation.Valid;
import lk.ac.ousl.cloud.product_service.dto.PagedResponse;
import lk.ac.ousl.cloud.product_service.dto.ProductRequest;
import lk.ac.ousl.cloud.product_service.dto.ProductResponse;
import lk.ac.ousl.cloud.product_service.service.ProductService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    /** GET /api/products?category=watches&page=0&size=20 */
    @GetMapping
    public PagedResponse<ProductResponse> list(@RequestParam(required = false) String category,
                                               @RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "20") int size) {
        return service.list(category, page, size);
    }

    /** GET /api/products/{id} */
    @GetMapping("/{id}")
    public ProductResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    /** GET /api/products/by-sku/{sku} - used by Order Service for the trusted price */
    @GetMapping("/by-sku/{sku}")
    public ProductResponse getBySku(@PathVariable String sku) {
        return service.getBySku(sku);
    }

    /** POST /api/products - add a product (admin) */
    @PostMapping
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest request) {
        ProductResponse created = service.create(request);
        return ResponseEntity.created(URI.create("/api/products/" + created.id())).body(created);
    }

    /** PUT /api/products/{id} - update details or price (admin) */
    @PutMapping("/{id}")
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        return service.update(id, request);
    }
}
