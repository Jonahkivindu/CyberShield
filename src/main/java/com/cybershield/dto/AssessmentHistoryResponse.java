package com.cybershield.dto;

import java.time.LocalDateTime;

public record AssessmentHistoryResponse(
        Long assessmentId,
        String assessmentCode,
        String categoryName,
        String status,
        String overallRiskLevel,
        LocalDateTime startedAt,
        LocalDateTime completedAt
) {
}