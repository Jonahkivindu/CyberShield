
package com.cybershield.dto;

import java.time.LocalDateTime;
import java.util.List;

public record AdminAssessmentResponse(
    Long id,
    String assessmentCode,
    String userName,
    String userEmail,
    String categoryName,
    String categoryCode,
    String status,
    String riskLevel,
    String summary,
    LocalDateTime startedAt,
    LocalDateTime completedAt,
    List<AnswerItem> answers,
    List<FindingItem> findings,
    List<MatchedRuleItem> matchedRules
) {
    public record AnswerItem(
        Long id,
        String factKey,
        String answerValue,
        String dataType
    ) {}

    public record FindingItem(
        Long id,
        String findingCode,
        String title,
        String description,
        String riskLevel,
        String categoryName,
        LocalDateTime createdAt
    ) {}

    public record MatchedRuleItem(
        Long id,
        String ruleCode,
        String ruleName,
        String explanation,
        LocalDateTime matchedAt
    ) {}
}
