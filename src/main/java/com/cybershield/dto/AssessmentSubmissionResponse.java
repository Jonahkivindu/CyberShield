package com.cybershield.dto;

import java.util.List;

public record AssessmentSubmissionResponse(
        Long assessmentId,
        String assessmentCode,
        String status,
        String overallRiskLevel,
        String summary,
        int matchedRuleCount,
        List<String> detectedThreats,
        List<String> recommendations,
        AiAnalysisResponse aiAnalysis
) {
}