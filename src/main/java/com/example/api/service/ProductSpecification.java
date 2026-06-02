package com.example.api.service;

import com.example.api.entity.Product;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;

public final class ProductSpecification {

    private ProductSpecification() {
    }

    public static Specification<Product> withFilters(String name, String category, Boolean active,
                                                     BigDecimal minPrice, BigDecimal maxPrice) {
        return (root, query, cb) -> {
            var predicates = cb.conjunction();

            if (name != null && !name.isBlank()) {
                predicates.getExpressions().add(
                        cb.like(cb.lower(root.get("name")), "%" + name.toLowerCase() + "%")
                );
            }
            if (category != null && !category.isBlank()) {
                predicates.getExpressions().add(
                        cb.equal(cb.lower(root.get("category")), category.toLowerCase())
                );
            }
            if (active != null) {
                predicates.getExpressions().add(cb.equal(root.get("active"), active));
            }
            if (minPrice != null) {
                predicates.getExpressions().add(cb.greaterThanOrEqualTo(root.get("price"), minPrice));
            }
            if (maxPrice != null) {
                predicates.getExpressions().add(cb.lessThanOrEqualTo(root.get("price"), maxPrice));
            }

            return predicates;
        };
    }
}
