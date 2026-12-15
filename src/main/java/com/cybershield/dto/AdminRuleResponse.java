
package com.cybershield.dto;

import java.time.LocalDateTime;
import java.util.List;

public record AdminRuleResponse(

        Long id,
        Long categoryId,
        String categoryName,
        String ruleCode,
        String name,
        String description,
        Integer priority,
        Boolean active,
        LocalDateTime createdAt,
        List<ConditionResponse> conditions,
        List<ConclusionResponse> conclusions,
        List<RecommendationResponse> recommendations

) {

    public record ConditionResponse(
            Long id,
            Integer conditionGroup,
            String factKey,
            String operator,
            String expectedValue
    ) {
    }

    public record ConclusionResponse(
            Long id,
            String conclusionType,
            String conclusionValue,
            String riskLevel
    ) {
    }

    public record RecommendationResponse(
            Long id,
            String code,
            String title
    ) {
    }
}
