package com.cybershield.service.inference;

import com.cybershield.entity.KnowledgeRule;
import com.cybershield.entity.Recommendation;
import com.cybershield.entity.RuleCondition;
import com.cybershield.entity.RuleConclusion;
import com.cybershield.service.knowledge.KnowledgeBaseService;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

@Service
public class InferenceEngine {

    private final KnowledgeBaseService knowledgeBaseService;

    public InferenceEngine(KnowledgeBaseService knowledgeBaseService) {
        this.knowledgeBaseService = knowledgeBaseService;
    }

    /**
     * Evaluates all active rules against supplied facts.
     *
     * Same condition group = AND.
     * Different condition groups = OR.
     */
    public InferenceResult evaluate(Map<String, Object> inputFacts) {

        return evaluateWithRules(
                inputFacts,
                knowledgeBaseService.getAllActiveRules()
        );
    }

    public InferenceResult evaluateForCategory(
            Long categoryId,
            Map<String, Object> inputFacts) {

        if (categoryId == null) {
            throw new IllegalArgumentException("Category ID cannot be null.");
        }

        return evaluateWithRules(
                inputFacts,
                knowledgeBaseService.getActiveRulesForCategory(categoryId)
        );
    }

    private InferenceResult evaluateWithRules(
            Map<String, Object> inputFacts,
            List<KnowledgeRule> rules) {

        if (inputFacts == null) {
            throw new IllegalArgumentException("Input facts cannot be null.");
        }

        Map<String, Object> facts = new LinkedHashMap<>(inputFacts);

        List<InferenceResult.MatchedRuleResult> matchedRules =
                new ArrayList<>();

        List<InferenceResult.ConclusionResult> conclusions =
                new ArrayList<>();

        Map<String, InferenceResult.RecommendationResult> recommendations =
                new LinkedHashMap<>();

        List<String> explanations = new ArrayList<>();

        Set<Long> processedRuleIds = new LinkedHashSet<>();

        String overallRiskLevel = "LOW";

        // Forward chaining: continue while new rules are matched
        // and new derived facts are generated.
        boolean newRuleMatched = true;
        int iteration = 0;
        int maximumIterations = rules.size() + 1;

        while (newRuleMatched && iteration < maximumIterations) {

            newRuleMatched = false;
            iteration++;

            for (KnowledgeRule rule : rules) {

                if (processedRuleIds.contains(rule.getId())) {
                    continue;
                }

                List<RuleCondition> conditions =
                        knowledgeBaseService.getConditions(rule.getId());

                if (conditions.isEmpty()) {
                    continue;
                }

                List<String> matchedGroups =
                        getMatchedGroups(conditions, facts);

                if (matchedGroups.isEmpty()) {
                    continue;
                }

                processedRuleIds.add(rule.getId());
                newRuleMatched = true;

                String explanation = buildExplanation(
                        rule, conditions, facts, matchedGroups
                );

                matchedRules.add(
                        new InferenceResult.MatchedRuleResult(
                                rule.getId(),
                                rule.getRuleCode(),
                                rule.getName(),
                                explanation
                        )
                );

                explanations.add(explanation);

                List<RuleConclusion> ruleConclusions =
                        knowledgeBaseService.getConclusions(rule.getId());

                for (RuleConclusion conclusion : ruleConclusions) {

                    String type = conclusion.getConclusionType();
                    String value = conclusion.getConclusionValue();
                    String risk = conclusion.getRiskLevel();

                    InferenceResult.ConclusionResult conclusionResult =
                            new InferenceResult.ConclusionResult(
                                    type, value, risk
                            );

                    if (!conclusions.contains(conclusionResult)) {
                        conclusions.add(conclusionResult);
                    }

                    // Preserve every detected threat independently.
                    if ("THREAT".equalsIgnoreCase(type)) {

                        @SuppressWarnings("unchecked")
                        Set<String> threats = (Set<String>) facts.computeIfAbsent(
                                "THREATS",
                                key -> new LinkedHashSet<String>()
                        );

                        threats.add(value);

                    } else if (!"RISK_LEVEL".equalsIgnoreCase(type)) {

                        facts.putIfAbsent(type, value);
                    }

                    // Store each conclusion as an independently addressable fact.
                    facts.put(
                            type.toUpperCase(Locale.ROOT) + ":" + value,
                            true
                    );

                    if (risk != null) {
                        overallRiskLevel = higherRisk(
                                overallRiskLevel, risk
                        );

                        facts.put("RISK_LEVEL", overallRiskLevel);
                    }
                }

                // Collect recommendations without duplicates.
                List<Recommendation> linkedRecommendations =
                        knowledgeBaseService.getRecommendations(rule.getId());

                for (Recommendation recommendation : linkedRecommendations) {

                    recommendations.putIfAbsent(
                            recommendation.getCode(),
                            new InferenceResult.RecommendationResult(
                                    recommendation.getCode(),
                                    recommendation.getTitle(),
                                    recommendation.getDescription(),
                                    recommendation.getActionSteps()
                            )
                    );
                }
            }
        }

        if (iteration >= maximumIterations && newRuleMatched) {
            explanations.add(
                    "Inference stopped after reaching the maximum iteration limit."
            );
        }

        if (matchedRules.isEmpty()) {
            explanations.add(
                    "No active knowledge-base rules matched the supplied facts. "
                    + "This does not prove that the activity or file is safe."
            );
        }

        return new InferenceResult(
                overallRiskLevel,
                matchedRules.size(),
                matchedRules,
                conclusions,
                new ArrayList<>(recommendations.values()),
                explanations,
                facts
        );
    }

    /**
     * Evaluates condition groups.
     * All conditions within one group must pass.
     * At least one group must pass.
     */
    private List<String> getMatchedGroups(
            List<RuleCondition> conditions,
            Map<String, Object> facts) {

        Map<Integer, List<RuleCondition>> groups = new TreeMap<>();

        for (RuleCondition condition : conditions) {
            groups.computeIfAbsent(
                    condition.getConditionGroup(),
                    key -> new ArrayList<>()
            ).add(condition);
        }

        List<String> matchedGroups = new ArrayList<>();

        for (Map.Entry<Integer, List<RuleCondition>> entry
                : groups.entrySet()) {

            boolean groupMatches = true;

            for (RuleCondition condition : entry.getValue()) {

                Object actualValue = facts.get(condition.getFactKey());

                if (!evaluateCondition(condition, facts, actualValue)) {
                    groupMatches = false;
                    break;
                }
            }

            if (groupMatches) {
                matchedGroups.add(String.valueOf(entry.getKey()));
            }
        }

        return matchedGroups;
    }

    /**
     * Supports all ten operators stored in the database.
     */
    private boolean evaluateCondition(
            RuleCondition condition,
            Map<String, Object> facts,
            Object actualValue) {

        String operator = condition.getOperator()
                .toUpperCase(Locale.ROOT);

        String expectedValue = condition.getExpectedValue();

        boolean exists = facts.containsKey(condition.getFactKey())
                && actualValue != null;

        return switch (operator) {

            case "EXISTS" -> exists;

            case "NOT_EXISTS" -> !exists;

            case "EQUALS" ->
                    exists && valuesEqual(actualValue, expectedValue);

            case "NOT_EQUALS" ->
                    exists && !valuesEqual(actualValue, expectedValue);

            case "CONTAINS" ->
                    exists && String.valueOf(actualValue)
                            .toLowerCase(Locale.ROOT)
                            .contains(expectedValue.toLowerCase(Locale.ROOT));

            case "NOT_CONTAINS" ->
                    exists && !String.valueOf(actualValue)
                            .toLowerCase(Locale.ROOT)
                            .contains(expectedValue.toLowerCase(Locale.ROOT));

            case "GREATER_THAN" ->
                    exists && compareValues(actualValue, expectedValue) != null
                            && compareValues(actualValue, expectedValue) > 0;

            case "LESS_THAN" ->
                    exists && compareValues(actualValue, expectedValue) != null
                            && compareValues(actualValue, expectedValue) < 0;

            case "GREATER_THAN_OR_EQUAL" ->
                    exists && compareValues(actualValue, expectedValue) != null
                            && compareValues(actualValue, expectedValue) >= 0;

            case "LESS_THAN_OR_EQUAL" ->
                    exists && compareValues(actualValue, expectedValue) != null
                            && compareValues(actualValue, expectedValue) <= 0;

            default -> false;
        };
    }

    /**
     * Compares numeric values numerically, booleans as booleans,
     * and other values as case-insensitive strings.
     */
    private boolean valuesEqual(Object actual, String expected) {

        if (actual == null || expected == null) {
            return actual == null && expected == null;
        }

        BigDecimal actualNumber = toBigDecimal(actual);
        BigDecimal expectedNumber = toBigDecimal(expected);

        if (actualNumber != null && expectedNumber != null) {
            return actualNumber.compareTo(expectedNumber) == 0;
        }

        Boolean actualBoolean = toBoolean(actual);
        Boolean expectedBoolean = toBoolean(expected);

        if (actualBoolean != null && expectedBoolean != null) {
            return actualBoolean.equals(expectedBoolean);
        }

        return String.valueOf(actual).equalsIgnoreCase(expected.trim());
    }

    /**
     * Numeric comparisons use BigDecimal.
     * Returns null if either value is not numeric,
     * signalling that the comparison cannot be evaluated.
     */
    private Integer compareValues(Object actual, String expected) {

        BigDecimal actualNumber = toBigDecimal(actual);
        BigDecimal expectedNumber = toBigDecimal(expected);

        if (actualNumber == null || expectedNumber == null) {
            return null;
        }

        return actualNumber.compareTo(expectedNumber);
    }

    private BigDecimal toBigDecimal(Object value) {

        if (value == null) {
            return null;
        }

        try {
            return new BigDecimal(String.valueOf(value).trim());
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private Boolean toBoolean(Object value) {

        if (value instanceof Boolean booleanValue) {
            return booleanValue;
        }

        if (value == null) {
            return null;
        }

        String text = String.valueOf(value).trim();

        if ("true".equalsIgnoreCase(text)) {
            return true;
        }

        if ("false".equalsIgnoreCase(text)) {
            return false;
        }

        return null;
    }

    /**
     * Builds an explanation showing the rule and the matching facts.
     */
    private String buildExplanation(
            KnowledgeRule rule,
            List<RuleCondition> conditions,
            Map<String, Object> facts,
            List<String> matchedGroups) {

        StringBuilder explanation = new StringBuilder();

        explanation.append("Rule ")
                .append(rule.getRuleCode())
                .append(" (")
                .append(rule.getName())
                .append(") matched. ");

        explanation.append("Matching condition group(s): ")
                .append(String.join(", ", matchedGroups))
                .append(". ");

        explanation.append("Evidence: ");

        List<String> evidence = new ArrayList<>();

        for (RuleCondition condition : conditions) {

            if (!matchedGroups.contains(
                    String.valueOf(condition.getConditionGroup()))) {
                continue;
            }

            Object actualValue = facts.get(condition.getFactKey());

            evidence.add(
                    condition.getFactKey()
                            + " " + condition.getOperator()
                            + " " + condition.getExpectedValue()
                            + " (actual: " + actualValue + ")"
            );
        }

        explanation.append(String.join("; ", evidence));

        return explanation.toString();
    }

    /**
     * Returns the higher of two risk levels.
     */
    private String higherRisk(String current, String candidate) {

        return riskRank(candidate) > riskRank(current)
                ? candidate.toUpperCase(Locale.ROOT)
                : current;
    }

    private int riskRank(String risk) {

        if (risk == null) {
            return 0;
        }

        return switch (risk.trim().toUpperCase(Locale.ROOT)) {
            case "LOW" -> 1;
            case "MEDIUM" -> 2;
            case "HIGH" -> 3;
            case "CRITICAL" -> 4;
            default -> 0;
        };
    }
}