package com.example.api.service;

import com.example.api.dto.CreateProductRequest;
import com.example.api.dto.ProductResponse;
import com.example.api.dto.UpdateProductRequest;
import com.example.api.entity.Product;
import com.example.api.exception.DuplicateResourceException;
import com.example.api.exception.ResourceNotFoundException;
import com.example.api.repository.ProductRepository;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ProductService {

    private final ProductRepository productRepository;

    @Retry(name = "productDbRetry")
    public ProductResponse create(CreateProductRequest request) {
        if (productRepository.existsBySku(request.sku())) {
            throw new DuplicateResourceException("Product with sku already exists: " + request.sku());
        }

        Product product = Product.builder()
                .name(request.name())
                .sku(request.sku())
                .category(request.category())
                .price(request.price())
                .quantity(request.quantity())
                .active(request.active())
                .build();

        Product saved = productRepository.save(product);
        log.info("Created product with id={} and sku={}", saved.getId(), saved.getSku());
        return map(saved);
    }

    @Transactional(readOnly = true)
    @Retry(name = "productDbRetry")
    public ProductResponse getById(Long id) {
        return map(findProduct(id));
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> getAll(String name, String category, Boolean active,
                                        BigDecimal minPrice, BigDecimal maxPrice,
                                        Pageable pageable) {
        Specification<Product> specification = ProductSpecification.withFilters(name, category, active, minPrice, maxPrice);
        return productRepository.findAll(specification, pageable).map(this::map);
    }

    @Retry(name = "productDbRetry")
    public ProductResponse update(Long id, UpdateProductRequest request) {
        Product product = findProduct(id);
        product.setName(request.name());
        product.setCategory(request.category());
        product.setPrice(request.price());
        product.setQuantity(request.quantity());
        product.setActive(request.active());
        Product saved = productRepository.save(product);
        log.info("Updated product with id={}", id);
        return map(saved);
    }

    @Retry(name = "productDbRetry")
    public void delete(Long id) {
        Product product = findProduct(id);
        productRepository.delete(product);
        log.info("Deleted product with id={}", id);
    }

    private Product findProduct(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
    }

    private ProductResponse map(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getSku(),
                product.getCategory(),
                product.getPrice(),
                product.getQuantity(),
                product.getActive(),
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }
}
