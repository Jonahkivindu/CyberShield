package com.cybershield.dto;

import java.util.Map;

public record AssessmentSubmissionRequest(
        String categoryCode,
        Map<String, Object> facts
) {
}