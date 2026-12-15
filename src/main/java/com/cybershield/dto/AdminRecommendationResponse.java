package com.cybershield.dto;

import java.time.LocalDateTime;

public record AdminRecommendationResponse(
        Long id,
        String code,
        String title,
        String description,
        String actionSteps,
        Boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}