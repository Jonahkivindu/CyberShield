
package com.cybershield.service;

import com.cybershield.dto.AdminRuleResponse;
import com.cybershield.dto.RuleManagementRequest;
import com.cybershield.entity.*;
import com.cybershield.repository.*;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class RuleManagementService {

    private static final Set<String> OPERATORS = Set.of(
            "EQUALS", "NOT_EQUALS",
            "CONTAINS", "NOT_CONTAINS",
            "GREATER_THAN", "LESS_THAN",
            "GREATER_THAN_OR_EQUAL",
            "LESS_THAN_OR_EQUAL",
            "EXISTS", "NOT_EXISTS"
    );

    private static final Set<String> RISK_LEVELS =
            Set.of("LOW", "MEDIUM", "HIGH", "CRITICAL");

    private final KnowledgeRuleRepository ruleRepository;
    private final ThreatCategoryRepository categoryRepository;
    private final RuleConditionRepository conditionRepository;
    private final RuleConclusionRepository conclusionRepository;
    private final RecommendationRepository recommendationRepository;
    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    public RuleManagementService(
            KnowledgeRuleRepository ruleRepository,
            ThreatCategoryRepository categoryRepository,
            RuleConditionRepository conditionRepository,
            RuleConclusionRepository conclusionRepository,
            RecommendationRepository recommendationRepository,
            AuditLogRepository auditLogRepository,
            UserRepository userRepository) {

        this.ruleRepository = ruleRepository;
        this.categoryRepository = categoryRepository;
        this.conditionRepository = conditionRepository;
        this.conclusionRepository = conclusionRepository;
        this.recommendationRepository = recommendationRepository;
        this.auditLogRepository = auditLogRepository;
        this.userRepository = userRepository;
    }

    public List<AdminRuleResponse> getAllRules() {

        return ruleRepository.findAllRulesWithDetails()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public AdminRuleResponse createRule(RuleManagementRequest request) {

        String code = normalizeCode(request.ruleCode());

        if (ruleRepository.findByRuleCode(code).isPresent()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A rule with this code already exists."
            );
        }

        KnowledgeRule rule = new KnowledgeRule();

        applyRequest(rule, request, code);

        KnowledgeRule saved = ruleRepository.save(rule);

        saveConditions(saved, request.conditions());
        saveConclusions(saved, request.conclusions());

        ruleRepository.flush();

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("ruleCode", saved.getRuleCode());
        details.put("ruleName", saved.getName());
        details.put("category", saved.getCategory().getName());
        details.put("priority", saved.getPriority());
        details.put("conditionCount",
                request.conditions() == null ? 0 : request.conditions().size());
        details.put("conclusionCount",
                request.conclusions() == null ? 0 : request.conclusions().size());

        saveAuditLog("CREATE", saved.getId(), details);

        return toResponse(saved);
    }

    public AdminRuleResponse updateRule(
            Long id, RuleManagementRequest request) {

        KnowledgeRule rule = findRule(id);

        String previousCode = rule.getRuleCode();
        String previousName = rule.getName();
        String previousCategory = rule.getCategory().getName();
        Integer previousPriority = rule.getPriority();

        String code = normalizeCode(request.ruleCode());

        Optional<KnowledgeRule> existing =
                ruleRepository.findByRuleCode(code);

        if (existing.isPresent()
                && !existing.get().getId().equals(id)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Another rule already uses this code."
            );
        }

        applyRequest(rule, request, code);

        conditionRepository.deleteByRule_Id(id);
        conclusionRepository.deleteByRule_Id(id);

        rule.getConditions().clear();
        rule.getConclusions().clear();

        ruleRepository.flush();

        saveConditions(rule, request.conditions());
        saveConclusions(rule, request.conclusions());

        KnowledgeRule saved = ruleRepository.save(rule);

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("previousRuleCode", previousCode);
        details.put("newRuleCode", saved.getRuleCode());
        details.put("previousRuleName", previousName);
        details.put("newRuleName", saved.getName());
        details.put("previousCategory", previousCategory);
        details.put("newCategory", saved.getCategory().getName());
        details.put("previousPriority", previousPriority);
        details.put("newPriority", saved.getPriority());
        details.put("conditionCount",
                request.conditions() == null ? 0 : request.conditions().size());
        details.put("conclusionCount",
                request.conclusions() == null ? 0 : request.conclusions().size());

        saveAuditLog("UPDATE", saved.getId(), details);

        return toResponse(saved);
    }

    public AdminRuleResponse updateRuleStatus(
            Long id, Boolean active) {

        if (active == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Active status is required."
            );
        }

        KnowledgeRule rule = findRule(id);

        boolean previousStatus =
                Boolean.TRUE.equals(rule.getIsActive());

        rule.setIsActive(active);

        KnowledgeRule saved = ruleRepository.save(rule);

        if (previousStatus != active) {

            Map<String, Object> details = new LinkedHashMap<>();
            details.put("ruleCode", saved.getRuleCode());
            details.put("ruleName", saved.getName());
            details.put(
                    "previousStatus",
                    previousStatus ? "ACTIVE" : "INACTIVE"
            );
            details.put(
                    "newStatus",
                    active ? "ACTIVE" : "INACTIVE"
            );

            saveAuditLog("UPDATE", saved.getId(), details);
        }

        return toResponse(saved);
    }

    private void saveAuditLog(
            String action,
            Long entityId,
            Map<String, Object> details) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getName() == null
                || authentication.getName().isBlank()) {

            throw new IllegalStateException(
                    "Unable to identify the administrator for audit logging."
            );
        }

        String administratorEmail = authentication.getName();

        User administrator = userRepository.findByEmail(
                administratorEmail.trim().toLowerCase(Locale.ROOT)
        ).orElseThrow(() -> new IllegalStateException(
                "Administrator account not found for audit logging."
        ));

        AuditLog auditLog = new AuditLog();

        auditLog.setUser(administrator);
        auditLog.setAction(action);
        auditLog.setEntityType("KNOWLEDGE_RULE");
        auditLog.setEntityId(entityId);
        auditLog.setDetails(details);

        auditLogRepository.save(auditLog);
    }

    private void applyRequest(
            KnowledgeRule rule,
            RuleManagementRequest request,
            String code) {

        ThreatCategory category = categoryRepository
                .findById(request.categoryId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Threat category not found."
                ));

        if (!Boolean.TRUE.equals(category.getIsActive())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot assign a rule to an inactive category."
            );
        }

        rule.setCategory(category);
        rule.setRuleCode(code);
        rule.setName(request.name().trim());
        rule.setDescription(request.description());
        rule.setPriority(request.priority());

        if (rule.getIsActive() == null) {
            rule.setIsActive(true);
        }

        Set<Long> recommendationIds =
                request.recommendationIds() == null
                        ? Set.of()
                        : new HashSet<>(request.recommendationIds());

        List<Recommendation> recommendations =
                recommendationRepository.findAllById(recommendationIds);

        if (recommendations.size() != recommendationIds.size()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "One or more recommendations were not found."
            );
        }

        rule.getRecommendations().clear();
        rule.getRecommendations().addAll(recommendations);
    }

    private void saveConditions(
            KnowledgeRule rule,
            List<RuleManagementRequest.ConditionRequest> requests) {

        if (requests == null) {
            return;
        }

        for (var request : requests) {

            String operator = request.operator()
                    .trim().toUpperCase(Locale.ROOT);

            if (!OPERATORS.contains(operator)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Unsupported condition operator: " + operator
                );
            }

            RuleCondition condition = new RuleCondition();

            condition.setRule(rule);
            condition.setConditionGroup(request.conditionGroup());
            condition.setFactKey(request.factKey().trim());
            condition.setOperator(operator);
            condition.setExpectedValue(request.expectedValue());

            conditionRepository.save(condition);
        }
    }

    private void saveConclusions(
            KnowledgeRule rule,
            List<RuleManagementRequest.ConclusionRequest> requests) {

        if (requests == null) {
            return;
        }

        for (var request : requests) {

            String type = request.conclusionType()
                    .trim().toUpperCase(Locale.ROOT);

            String risk = request.riskLevel() == null
                    || request.riskLevel().isBlank()
                    ? null
                    : request.riskLevel().trim().toUpperCase(Locale.ROOT);

            if (risk != null && !RISK_LEVELS.contains(risk)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid risk level: " + risk
                );
            }

            RuleConclusion conclusion = new RuleConclusion();

            conclusion.setRule(rule);
            conclusion.setConclusionType(type);
            conclusion.setConclusionValue(
                    request.conclusionValue().trim()
            );
            conclusion.setRiskLevel(risk);

            conclusionRepository.save(conclusion);
        }
    }

    private KnowledgeRule findRule(Long id) {
        return ruleRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Knowledge base rule not found."
                ));
    }

    private String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }

    private AdminRuleResponse toResponse(KnowledgeRule rule) {

        List<AdminRuleResponse.ConditionResponse> conditions =
                conditionRepository
                        .findByRule_IdOrderByConditionGroupAscIdAsc(rule.getId())
                        .stream()
                        .map(c -> new AdminRuleResponse.ConditionResponse(
                                c.getId(),
                                c.getConditionGroup(),
                                c.getFactKey(),
                                c.getOperator(),
                                c.getExpectedValue()
                        ))
                        .toList();

        List<AdminRuleResponse.ConclusionResponse> conclusions =
                conclusionRepository.findByRule_Id(rule.getId())
                        .stream()
                        .map(c -> new AdminRuleResponse.ConclusionResponse(
                                c.getId(),
                                c.getConclusionType(),
                                c.getConclusionValue(),
                                c.getRiskLevel()
                        ))
                        .toList();

        List<AdminRuleResponse.RecommendationResponse> recommendations =
                rule.getRecommendations()
                        .stream()
                        .map(r -> new AdminRuleResponse.RecommendationResponse(
                                r.getId(),
                                r.getCode(),
                                r.getTitle()
                        ))
                        .toList();

        return new AdminRuleResponse(
                rule.getId(),
                rule.getCategory().getId(),
                rule.getCategory().getName(),
                rule.getRuleCode(),
                rule.getName(),
                rule.getDescription(),
                rule.getPriority(),
                rule.getIsActive(),
                rule.getCreatedAt(),
                conditions,
                conclusions,
                recommendations
        );
    }
}
