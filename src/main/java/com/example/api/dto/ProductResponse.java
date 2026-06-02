package com.example.api.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ProductResponse(
        Long id,
        String name,
        String sku,
        String category,
        BigDecimal price,
        Integer quantity,
        Boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
