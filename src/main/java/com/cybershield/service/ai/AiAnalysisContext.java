package com.cybershield.service.ai;

import java.util.List;
import java.util.Map;

/**
 * Input snapshot passed to an AI analysis provider alongside rule-engine outputs.
 */
public record AiAnalysisContext(
        String categoryCode,
        String categoryName,
        String overallRiskLevel,
        Map<String, Object> facts,
        List<String> detectedThreats,
        List<String> matchedRuleExplanations,
        List<String> ruleRecommendations
) {
}
