package com.cybershield.service.inference;

import java.util.Collections;
import java.util.List;
import java.util.Map;

public record InferenceResult(
        String overallRiskLevel,
        int matchedRuleCount,
        List<MatchedRuleResult> matchedRules,
        List<ConclusionResult> conclusions,
        List<RecommendationResult> recommendations,
        List<String> explanations,
        Map<String, Object> derivedFacts
) {

    public InferenceResult {
        matchedRules = List.copyOf(matchedRules);
        conclusions = List.copyOf(conclusions);
        recommendations = List.copyOf(recommendations);
        explanations = List.copyOf(explanations);
        derivedFacts = Collections.unmodifiableMap(
                new java.util.LinkedHashMap<>(derivedFacts)
        );
    }

    public record MatchedRuleResult(
            Long ruleId,
            String ruleCode,
            String ruleName,
            String explanation
    ) {}

    public record ConclusionResult(
            String conclusionType,
            String conclusionValue,
            String riskLevel
    ) {}

    public record RecommendationResult(
            String code,
            String title,
            String description,
            String actionSteps
    ) {}
}