package com.cybershield.service.inference;

import com.cybershield.entity.KnowledgeRule;
import com.cybershield.entity.Recommendation;
import com.cybershield.entity.RuleConclusion;
import com.cybershield.entity.RuleCondition;
import com.cybershield.service.knowledge.KnowledgeBaseService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class InferenceEngineTest {

    @Test
    void evaluatesAndWithinGroupAndOrAcrossGroups() {
        KnowledgeBaseService kb = mock(KnowledgeBaseService.class);
        KnowledgeRule rule = buildRule(1L, "PHISH-001", "Phishing Detection");

        // Group 1: unknown_sender=true AND requests_password=true
        // Group 2: urgent_language=true AND link_domain CONTAINS "login"
        List<RuleCondition> conditions = List.of(
                condition(1L, rule, 1, "unknown_sender", "EQUALS", "true"),
                condition(2L, rule, 1, "requests_password", "EQUALS", "true"),
                condition(3L, rule, 2, "urgent_language", "EQUALS", "true"),
                condition(4L, rule, 2, "link_domain", "CONTAINS", "login")
        );

        RuleConclusion threat = conclusion(rule, "THREAT", "POSSIBLE_PHISHING", null);
        RuleConclusion risk = conclusion(rule, "RISK_LEVEL", "HIGH", "HIGH");
        Recommendation rec = recommendation("REC-1", "Verify sender");

        when(kb.getAllActiveRules()).thenReturn(List.of(rule));
        when(kb.getConditions(1L)).thenReturn(conditions);
        when(kb.getConclusions(1L)).thenReturn(List.of(threat, risk));
        when(kb.getRecommendations(1L)).thenReturn(List.of(rec));

        InferenceEngine engine = new InferenceEngine(kb);

        // Group 1 fails (requests_password=false), but Group 2 passes
        InferenceResult result = engine.evaluate(Map.of(
                "unknown_sender", true,
                "requests_password", false,
                "urgent_language", true,
                "link_domain", "https://secure-login-verify.example"
        ));

        assertThat(result.matchedRuleCount()).isEqualTo(1);
        assertThat(result.overallRiskLevel()).isEqualTo("HIGH");
        assertThat(result.recommendations()).hasSize(1);
        assertThat(result.explanations().get(0)).contains("Matching condition group(s): 2");
    }

    @Test
    void chainsDerivedFactsAcrossMultipleIterationsAndRanksHighestRisk() {
        KnowledgeBaseService kb = mock(KnowledgeBaseService.class);
        KnowledgeRule passRule = buildRule(10L, "PASS-001", "Weak Password");
        KnowledgeRule escalateRule = buildRule(11L, "ESC-001", "Critical Escalation");

        when(kb.getAllActiveRules()).thenReturn(List.of(passRule, escalateRule));

        when(kb.getConditions(10L)).thenReturn(List.of(
                condition(10L, passRule, 1, "password_length", "LESS_THAN", "12"),
                condition(11L, passRule, 1, "password_is_common", "EQUALS", "true")
        ));
        when(kb.getConclusions(10L)).thenReturn(List.of(
                conclusion(passRule, "THREAT", "WEAK_PASSWORD", null),
                conclusion(passRule, "RISK_LEVEL", "MEDIUM", "MEDIUM")
        ));
        when(kb.getRecommendations(10L)).thenReturn(List.of());

        // Rule 11 chains on the derived fact "THREAT:WEAK_PASSWORD" produced by Rule 10
        when(kb.getConditions(11L)).thenReturn(List.of(
                condition(12L, escalateRule, 1, "THREAT:WEAK_PASSWORD", "EXISTS", "true"),
                condition(13L, escalateRule, 1, "mfa_enabled", "NOT_EQUALS", "true")
        ));
        when(kb.getConclusions(11L)).thenReturn(List.of(
                conclusion(escalateRule, "RISK_LEVEL", "CRITICAL", "CRITICAL")
        ));
        when(kb.getRecommendations(11L)).thenReturn(List.of());

        InferenceEngine engine = new InferenceEngine(kb);

        InferenceResult result = engine.evaluate(Map.of(
                "password_length", 8,
                "password_is_common", true,
                "mfa_enabled", false
        ));

        assertThat(result.matchedRuleCount()).isEqualTo(2);
        assertThat(result.overallRiskLevel()).isEqualTo("CRITICAL");
        assertThat(result.derivedFacts()).containsEntry("THREAT:WEAK_PASSWORD", true);
    }

    @Test
    void supportsNumericBoundaryAndPresenceOperators() {
        KnowledgeBaseService kb = mock(KnowledgeBaseService.class);
        KnowledgeRule rule = buildRule(20L, "OPS-001", "Operator Coverage");

        when(kb.getAllActiveRules()).thenReturn(List.of(rule));
        when(kb.getConditions(20L)).thenReturn(List.of(
                condition(20L, rule, 1, "failed_logins", "GREATER_THAN_OR_EQUAL", "5"),
                condition(21L, rule, 1, "failed_logins", "LESS_THAN_OR_EQUAL", "10"),
                condition(22L, rule, 1, "failed_logins", "GREATER_THAN", "4"),
                condition(23L, rule, 1, "notes", "NOT_CONTAINS", "verified"),
                condition(24L, rule, 1, "unseen_flag", "NOT_EXISTS", "ignored")
        ));
        when(kb.getConclusions(20L)).thenReturn(List.of(
                conclusion(rule, "RISK_LEVEL", "MEDIUM", "MEDIUM")
        ));
        when(kb.getRecommendations(20L)).thenReturn(List.of());

        InferenceEngine engine = new InferenceEngine(kb);

        InferenceResult result = engine.evaluate(Map.of(
                "failed_logins", 5,
                "notes", "suspicious login burst"
        ));

        assertThat(result.matchedRuleCount()).isEqualTo(1);
        assertThat(result.overallRiskLevel()).isEqualTo("MEDIUM");
    }

    @Test
    void returnsLowRiskWithExplanationWhenNoRulesMatch() {
        KnowledgeBaseService kb = mock(KnowledgeBaseService.class);
        when(kb.getAllActiveRules()).thenReturn(List.of());

        InferenceEngine engine = new InferenceEngine(kb);
        InferenceResult result = engine.evaluate(Map.of("unknown_sender", false));

        assertThat(result.matchedRuleCount()).isZero();
        assertThat(result.overallRiskLevel()).isEqualTo("LOW");
        assertThat(result.explanations())
                .anySatisfy(msg -> assertThat(msg).contains("No active knowledge-base rules matched"));
    }

    private KnowledgeRule buildRule(Long id, String code, String name) {
        KnowledgeRule rule = new KnowledgeRule();
        rule.setId(id);
        rule.setRuleCode(code);
        rule.setName(name);
        return rule;
    }

    private RuleCondition condition(
            Long id,
            KnowledgeRule rule,
            int group,
            String factKey,
            String operator,
            String expectedValue) {
        RuleCondition cond = new RuleCondition();
        cond.setId(id);
        cond.setRule(rule);
        cond.setConditionGroup(group);
        cond.setFactKey(factKey);
        cond.setOperator(operator);
        cond.setExpectedValue(expectedValue);
        return cond;
    }

    private RuleConclusion conclusion(
            KnowledgeRule rule,
            String type,
            String value,
            String riskLevel) {
        RuleConclusion c = new RuleConclusion();
        c.setRule(rule);
        c.setConclusionType(type);
        c.setConclusionValue(value);
        c.setRiskLevel(riskLevel);
        return c;
    }

    private Recommendation recommendation(String code, String title) {
        Recommendation rec = new Recommendation();
        rec.setCode(code);
        rec.setTitle(title);
        rec.setDescription("Description");
        rec.setActionSteps("Steps");
        return rec;
    }
}
