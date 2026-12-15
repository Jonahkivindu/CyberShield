package com.cybershield.service.knowledge;

import com.cybershield.entity.KnowledgeRule;
import com.cybershield.entity.Recommendation;
import com.cybershield.entity.RuleCondition;
import com.cybershield.entity.RuleConclusion;
import com.cybershield.entity.ThreatCategory;
import com.cybershield.repository.KnowledgeRuleRepository;
import com.cybershield.repository.RecommendationRepository;
import com.cybershield.repository.RuleConditionRepository;
import com.cybershield.repository.RuleConclusionRepository;
import com.cybershield.repository.ThreatCategoryRepository;

import jakarta.persistence.EntityNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class KnowledgeBaseService {

    private final ThreatCategoryRepository threatCategoryRepository;
    private final KnowledgeRuleRepository knowledgeRuleRepository;
    private final RuleConditionRepository ruleConditionRepository;
    private final RuleConclusionRepository ruleConclusionRepository;

    public KnowledgeBaseService(
            ThreatCategoryRepository threatCategoryRepository,
            KnowledgeRuleRepository knowledgeRuleRepository,
            RuleConditionRepository ruleConditionRepository,
            RuleConclusionRepository ruleConclusionRepository) {

        this.threatCategoryRepository = threatCategoryRepository;
        this.knowledgeRuleRepository = knowledgeRuleRepository;
        this.ruleConditionRepository = ruleConditionRepository;
        this.ruleConclusionRepository = ruleConclusionRepository;
    }

    // Retrieve all active cybersecurity threat categories.
    public List<ThreatCategory> getActiveCategories() {
        return threatCategoryRepository.findByIsActiveTrue();
    }

    // Retrieve all active rules, ordered by priority.
    public List<KnowledgeRule> getAllActiveRules() {
        return knowledgeRuleRepository.findByIsActiveTrueOrderByPriorityDesc();
    }

    // Retrieve active rules belonging to a specific category.
    public List<KnowledgeRule> getActiveRulesForCategory(Long categoryId) {

        if (categoryId == null) {
            throw new IllegalArgumentException("Category ID cannot be null.");
        }

        return knowledgeRuleRepository
                .findByCategory_IdAndIsActiveTrue(categoryId);
    }

    // Retrieve a rule using its database ID.
    public KnowledgeRule getRuleById(Long ruleId) {

        return knowledgeRuleRepository.findById(ruleId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Knowledge rule not found with ID: " + ruleId));
    }

    // Retrieve a rule's conditions in the correct evaluation order.
    public List<RuleCondition> getConditions(Long ruleId) {

        return ruleConditionRepository
                .findByRule_IdOrderByConditionGroupAscIdAsc(ruleId);
    }

    // Retrieve all conclusions belonging to a rule.
    public List<RuleConclusion> getConclusions(Long ruleId) {

        return ruleConclusionRepository.findByRule_Id(ruleId);
    }

    // Retrieve recommendations linked to a rule.
    public List<Recommendation> getRecommendations(Long ruleId) {

        KnowledgeRule rule = getRuleById(ruleId);

        if (rule.getRecommendations() == null) {
            return List.of();
        }

        return new ArrayList<>(rule.getRecommendations());
    }

    // Retrieve a complete rule with its conditions, conclusions and recommendations.
    public KnowledgeRule getCompleteRule(Long ruleId) {

        KnowledgeRule rule = getRuleById(ruleId);

        // Access these relationships while the transaction is active.
        rule.getConditions().size();
        rule.getConclusions().size();
        rule.getRecommendations().size();

        return rule;
    }
}