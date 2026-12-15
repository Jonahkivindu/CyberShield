package com.cybershield.dto;

import java.time.LocalDateTime;
import java.util.Map;

public record AuditLogResponse(
        Long id,
        String userName,
        String userEmail,
        String action,
        String entityType,
        Long entityId,
        Map<String, Object> details,
        LocalDateTime createdAt
) {
}