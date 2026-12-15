
package com.cybershield.dto;

import java.time.LocalDateTime;
import java.util.List;

public record AssessmentDetailResponse(
        Long assessmentId,
        String assessmentCode,
        String categoryName,
        String status,
        String overallRiskLevel,
        String summary,
        LocalDateTime startedAt,
        LocalDateTime completedAt,
        List<FindingDetail> findings,
        List<RecommendationDetail> recommendations,
        List<MatchedRuleDetail> matchedRules,
        List<AnswerDetail> answers,
        AiAnalysisResponse aiAnalysis
) {
    public record FindingDetail(
            String findingCode,
            String title,
            String description,
            String riskLevel
    ) {}

    public record RecommendationDetail(
            String title,
            String description,
            String actionSteps
    ) {}

    public record MatchedRuleDetail(
            String ruleCode,
            String ruleName,
            String explanation
    ) {}

    public record AnswerDetail(
            String factKey,
            String answerValue,
            String dataType
    ) {}
}
