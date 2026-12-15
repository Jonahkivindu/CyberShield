package com.cybershield.dto;

import java.time.LocalDateTime;

public record AdminCategoryResponse(
        Long id,
        String code,
        String name,
        String description,
        Boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}