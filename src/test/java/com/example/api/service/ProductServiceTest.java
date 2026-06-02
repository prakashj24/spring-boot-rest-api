package com.example.api.service;

import com.example.api.dto.CreateProductRequest;
import com.example.api.entity.Product;
import com.example.api.exception.DuplicateResourceException;
import com.example.api.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductService productService;

    @Test
    void shouldCreateProduct() {
        CreateProductRequest request = new CreateProductRequest(
                "Laptop", "SKU-1", "electronics", new BigDecimal("1200.00"), 10, true
        );

        when(productRepository.existsBySku("SKU-1")).thenReturn(false);
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> {
            Product product = invocation.getArgument(0);
            product.setId(1L);
            return product;
        });

        var response = productService.create(request);

        assertEquals(1L, response.id());
        assertEquals("Laptop", response.name());
        assertEquals("SKU-1", response.sku());
    }

    @Test
    void shouldThrowWhenSkuAlreadyExists() {
        CreateProductRequest request = new CreateProductRequest(
                "Laptop", "SKU-1", "electronics", new BigDecimal("1200.00"), 10, true
        );

        when(productRepository.existsBySku("SKU-1")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> productService.create(request));
    }
}
