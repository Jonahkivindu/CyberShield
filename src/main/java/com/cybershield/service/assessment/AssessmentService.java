package com.cybershield.service.assessment;

import com.cybershield.dto.AiAnalysisResponse;
import com.cybershield.dto.AssessmentDetailResponse;
import com.cybershield.dto.AssessmentHistoryResponse;
import com.cybershield.dto.AssessmentSubmissionRequest;
import com.cybershield.dto.AssessmentSubmissionResponse;

import com.cybershield.entity.Assessment;
import com.cybershield.entity.AssessmentAnswer;
import com.cybershield.entity.AssessmentFinding;
import com.cybershield.entity.AuditLog;
import com.cybershield.entity.KnowledgeRule;
import com.cybershield.entity.MatchedRule;
import com.cybershield.entity.RuleConclusion;
import com.cybershield.entity.ThreatCategory;
import com.cybershield.entity.User;

import com.cybershield.repository.AssessmentAnswerRepository;
import com.cybershield.repository.AssessmentFindingRepository;
import com.cybershield.repository.AssessmentRepository;
import com.cybershield.repository.AuditLogRepository;
import com.cybershield.repository.MatchedRuleRepository;
import com.cybershield.repository.ThreatCategoryRepository;
import com.cybershield.repository.UserRepository;

import com.cybershield.service.ai.AiAnalysisContext;
import com.cybershield.service.ai.HybridAiAdvisorService;
import com.cybershield.service.inference.InferenceEngine;
import com.cybershield.service.inference.InferenceResult;
import com.cybershield.service.knowledge.KnowledgeBaseService;

import jakarta.persistence.EntityNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class AssessmentService {

    private final UserRepository userRepository;
    private final ThreatCategoryRepository threatCategoryRepository;
    private final AssessmentRepository assessmentRepository;
    private final AssessmentAnswerRepository assessmentAnswerRepository;
    private final AssessmentFindingRepository assessmentFindingRepository;
    private final MatchedRuleRepository matchedRuleRepository;
    private final AuditLogRepository auditLogRepository;

    private final InferenceEngine inferenceEngine;
    private final KnowledgeBaseService knowledgeBaseService;
    private final HybridAiAdvisorService hybridAiAdvisorService;

    public AssessmentService(
            UserRepository userRepository,
            ThreatCategoryRepository threatCategoryRepository,
            AssessmentRepository assessmentRepository,
            AssessmentAnswerRepository assessmentAnswerRepository,
            AssessmentFindingRepository assessmentFindingRepository,
            MatchedRuleRepository matchedRuleRepository,
            AuditLogRepository auditLogRepository,
            InferenceEngine inferenceEngine,
            KnowledgeBaseService knowledgeBaseService,
            HybridAiAdvisorService hybridAiAdvisorService) {

        this.userRepository = userRepository;
        this.threatCategoryRepository = threatCategoryRepository;
        this.assessmentRepository = assessmentRepository;
        this.assessmentAnswerRepository = assessmentAnswerRepository;
        this.assessmentFindingRepository = assessmentFindingRepository;
        this.matchedRuleRepository = matchedRuleRepository;
        this.auditLogRepository = auditLogRepository;
        this.inferenceEngine = inferenceEngine;
        this.knowledgeBaseService = knowledgeBaseService;
        this.hybridAiAdvisorService = hybridAiAdvisorService;
    }

    @Transactional
    public AssessmentSubmissionResponse submitAssessment(
            String userEmail,
            AssessmentSubmissionRequest request) {

        if (request == null
                || request.categoryCode() == null
                || request.categoryCode().isBlank()
                || request.facts() == null
                || request.facts().isEmpty()) {

            throw new IllegalArgumentException(
                    "A category and assessment facts are required."
            );
        }

        // 1. Find the authenticated user.
        User user = userRepository.findByEmail(
                userEmail.trim().toLowerCase(Locale.ROOT)
        ).orElseThrow(() -> new EntityNotFoundException(
                "User account not found."
        ));

        // 2. Find the selected threat category.
        ThreatCategory category = threatCategoryRepository
                .findByCode(request.categoryCode().trim())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Threat category not found: "
                                + request.categoryCode()
                ));

        // 3. Execute the inference engine.
        Map<String, Object> inputFacts =
                new LinkedHashMap<>(request.facts());

        InferenceResult result = inferenceEngine.evaluateForCategory(
                category.getId(),
                inputFacts
        );

        // 4. Create and save the assessment.
        Assessment assessment = new Assessment();

        String assessmentCode = "CSA-"
                + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 12)
                .toUpperCase(Locale.ROOT);

        assessment.setUser(user);
        assessment.setCategory(category);
        assessment.setAssessmentCode(assessmentCode);
        assessment.setStatus("COMPLETED");
        assessment.setStartedAt(LocalDateTime.now());
        assessment.setCompletedAt(LocalDateTime.now());
        assessment.setOverallRiskLevel(result.overallRiskLevel());

        // CHANGE A: fixed, user-friendly summary
        assessment.setSummary(
                "Your security assessment has been completed. "
                + "Review the findings and recommended actions below."
        );

        assessment.setCompletedAt(LocalDateTime.now());

        assessment = assessmentRepository.save(assessment);

        // 5. Save submitted answers.
        for (Map.Entry<String, Object> entry : inputFacts.entrySet()) {

            AssessmentAnswer answer = new AssessmentAnswer();

            answer.setAssessment(assessment);
            answer.setFactKey(entry.getKey());
            answer.setAnswerValue(
                    entry.getValue() == null
                            ? null
                            : String.valueOf(entry.getValue())
            );
            answer.setDataType(detectDataType(entry.getValue()));

            assessmentAnswerRepository.save(answer);
        }

        // 6. Save every matched rule.
        for (InferenceResult.MatchedRuleResult matched
                : result.matchedRules()) {

            KnowledgeRule rule =
                    knowledgeBaseService.getRuleById(matched.ruleId());

            MatchedRule matchedRule = new MatchedRule();

            matchedRule.setAssessment(assessment);
            matchedRule.setRule(rule);
            matchedRule.setRuleCodeSnapshot(matched.ruleCode());
            matchedRule.setRuleNameSnapshot(matched.ruleName());
            matchedRule.setExplanation(matched.explanation());

            matchedRuleRepository.save(matchedRule);
        }

        // 7. Save detected threats as assessment findings.
        List<String> detectedThreats = new ArrayList<>();

        for (InferenceResult.MatchedRuleResult matched
                : result.matchedRules()) {

            List<RuleConclusion> ruleConclusions =
                    knowledgeBaseService.getConclusions(matched.ruleId());

            String ruleRisk = null;

            for (RuleConclusion conclusion : ruleConclusions) {

                if ("RISK_LEVEL".equalsIgnoreCase(
                        conclusion.getConclusionType())) {

                    ruleRisk = conclusion.getRiskLevel() != null
                            ? conclusion.getRiskLevel()
                            : conclusion.getConclusionValue();

                    break;
                }
            }

            for (RuleConclusion conclusion : ruleConclusions) {

                if (!"THREAT".equalsIgnoreCase(
                        conclusion.getConclusionType())) {
                    continue;
                }

                String threat = conclusion.getConclusionValue();

                if (threat == null || threat.isBlank()) {
                    continue;
                }

                AssessmentFinding finding = new AssessmentFinding();

                finding.setAssessment(assessment);
                finding.setCategory(category);
                finding.setFindingCode(
                        "FND-" + UUID.randomUUID()
                                .toString()
                                .replace("-", "")
                                .substring(0, 12)
                                .toUpperCase(Locale.ROOT)
                );

                finding.setTitle(formatThreatTitle(threat));

                // CHANGE B: descriptive, fact-aware finding description
                finding.setDescription(
                        buildThreatDescription(threat, inputFacts)
                );

                finding.setRiskLevel(
                        ruleRisk != null
                                ? ruleRisk
                                : result.overallRiskLevel()
                );

                assessmentFindingRepository.save(finding);

                detectedThreats.add(threat);
            }
        }

        // 8. Save an audit log.
        AuditLog auditLog = new AuditLog();

        auditLog.setUser(user);
        auditLog.setAction("ASSESSMENT_COMPLETED");
        auditLog.setEntityType("ASSESSMENT");
        auditLog.setEntityId(assessment.getId());

        Map<String, Object> auditDetails = new LinkedHashMap<>();
        auditDetails.put("assessmentCode", assessmentCode);
        auditDetails.put("category", category.getCode());
        auditDetails.put("riskLevel", result.overallRiskLevel());
        auditDetails.put("matchedRuleCount", result.matchedRuleCount());

        auditLog.setDetails(auditDetails);

        auditLogRepository.save(auditLog);

        // 9. Prepare recommendations for the response.
        List<String> recommendationTitles = result.recommendations()
                .stream()
                .map(InferenceResult.RecommendationResult::title)
                .distinct()
                .toList();

        // 10. Generate hybrid AI insights (Gemini Free Tier with offline fallback) alongside the rulebase.
        List<String> distinctThreats = detectedThreats.stream().distinct().toList();
        AiAnalysisContext aiContext = new AiAnalysisContext(
                category.getCode(),
                category.getName(),
                result.overallRiskLevel(),
                inputFacts,
                distinctThreats,
                result.explanations(),
                recommendationTitles
        );
        AiAnalysisResponse aiAnalysis = hybridAiAdvisorService.analyze(aiContext);
        hybridAiAdvisorService.applyToAssessment(assessment, aiAnalysis);
        assessmentRepository.save(assessment);

        // 11. Return the completed assessment.
        return new AssessmentSubmissionResponse(
                assessment.getId(),
                assessment.getAssessmentCode(),
                assessment.getStatus(),
                assessment.getOverallRiskLevel(),
                assessment.getSummary(),
                result.matchedRuleCount(),
                distinctThreats,
                recommendationTitles,
                aiAnalysis
        );
    }

    @Transactional(readOnly = true)
    public AssessmentDetailResponse getAssessmentDetails(
            String userEmail,
            Long assessmentId
    ) {

        User user = userRepository.findByEmail(
                userEmail.trim().toLowerCase()
        ).orElseThrow(() ->
                new IllegalArgumentException("User account not found.")
        );

        Assessment assessment = assessmentRepository
                .findByIdAndUser_Id(assessmentId, user.getId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Assessment not found or you are not authorised to access it."
                        )
                );

        List<AssessmentDetailResponse.FindingDetail> findings =
                assessmentFindingRepository.findByAssessment_Id(assessmentId)
                        .stream()
                        .map(finding ->
                                new AssessmentDetailResponse.FindingDetail(
                                        finding.getFindingCode(),
                                        finding.getTitle(),
                                        finding.getDescription(),
                                        finding.getRiskLevel()
                                )
                        )
                        .toList();

        // Load matched rules once, then derive both recommendations and
        // the matched-rule detail list from them.
        List<MatchedRule> savedMatchedRules =
                matchedRuleRepository.findByAssessment_Id(assessmentId);

        Map<Long, AssessmentDetailResponse.RecommendationDetail>
                recommendationMap = new LinkedHashMap<>();

        for (MatchedRule matchedRule : savedMatchedRules) {

            KnowledgeRule rule = matchedRule.getRule();

            if (rule == null || rule.getRecommendations() == null) {
                continue;
            }

            rule.getRecommendations().forEach(recommendation -> {

                recommendationMap.putIfAbsent(
                        recommendation.getId(),
                        new AssessmentDetailResponse.RecommendationDetail(
                                recommendation.getTitle(),
                                recommendation.getDescription(),
                                recommendation.getActionSteps()
                        )
                );
            });
        }

        List<AssessmentDetailResponse.RecommendationDetail> recommendations =
                new ArrayList<>(recommendationMap.values());

        List<AssessmentDetailResponse.MatchedRuleDetail> matchedRules =
                savedMatchedRules.stream()
                        .map(rule ->
                                new AssessmentDetailResponse.MatchedRuleDetail(
                                        rule.getRuleCodeSnapshot(),
                                        rule.getRuleNameSnapshot(),
                                        rule.getExplanation()
                                )
                        )
                        .toList();

        List<AssessmentDetailResponse.AnswerDetail> answers =
                assessmentAnswerRepository.findByAssessment_Id(assessmentId)
                        .stream()
                        .map(answer ->
                                new AssessmentDetailResponse.AnswerDetail(
                                        answer.getFactKey(),
                                        answer.getAnswerValue(),
                                        answer.getDataType()
                                )
                        )
                        .toList();

        AiAnalysisResponse aiAnalysis = hybridAiAdvisorService.extractFromAssessment(assessment);
        if (aiAnalysis == null) {
            aiAnalysis = hybridAiAdvisorService.analyze(
                    buildAiContextFromDetails(assessment, findings, recommendations, matchedRules, answers)
            );
        }

        return new AssessmentDetailResponse(
                assessment.getId(),
                assessment.getAssessmentCode(),
                assessment.getCategory().getName(),
                assessment.getStatus(),
                assessment.getOverallRiskLevel(),
                assessment.getSummary(),
                assessment.getStartedAt(),
                assessment.getCompletedAt(),
                findings,
                recommendations,
                matchedRules,
                answers,
                aiAnalysis
        );
    }

    @Transactional
    public AiAnalysisResponse regenerateAiAnalysis(String userEmail, Long assessmentId) {
        AssessmentDetailResponse details = getAssessmentDetails(userEmail, assessmentId);
        Assessment assessment = assessmentRepository.findById(assessmentId)
                .orElseThrow(() -> new IllegalArgumentException("Assessment not found."));

        AiAnalysisContext context = buildAiContextFromDetails(
                assessment,
                details.findings(),
                details.recommendations(),
                details.matchedRules(),
                details.answers()
        );

        AiAnalysisResponse aiAnalysis = hybridAiAdvisorService.analyze(context);
        hybridAiAdvisorService.applyToAssessment(assessment, aiAnalysis);
        assessmentRepository.save(assessment);
        return aiAnalysis;
    }

    private AiAnalysisContext buildAiContextFromDetails(
            Assessment assessment,
            List<AssessmentDetailResponse.FindingDetail> findings,
            List<AssessmentDetailResponse.RecommendationDetail> recommendations,
            List<AssessmentDetailResponse.MatchedRuleDetail> matchedRules,
            List<AssessmentDetailResponse.AnswerDetail> answers) {

        Map<String, Object> facts = new LinkedHashMap<>();
        for (AssessmentDetailResponse.AnswerDetail answer : answers) {
            facts.put(answer.factKey(), answer.answerValue());
        }

        List<String> detectedThreats = findings.stream()
                .map(AssessmentDetailResponse.FindingDetail::title)
                .toList();

        List<String> ruleExplanations = matchedRules.stream()
                .map(AssessmentDetailResponse.MatchedRuleDetail::explanation)
                .toList();

        List<String> recommendationTitles = recommendations.stream()
                .map(AssessmentDetailResponse.RecommendationDetail::title)
                .toList();

        return new AiAnalysisContext(
                assessment.getCategory().getCode(),
                assessment.getCategory().getName(),
                assessment.getOverallRiskLevel(),
                facts,
                detectedThreats,
                ruleExplanations,
                recommendationTitles
        );
    }

    @Transactional(readOnly = true)
    public List<AssessmentHistoryResponse> getAssessmentHistory(String userEmail) {

        User user = userRepository.findByEmail(
                userEmail.trim().toLowerCase()
        ).orElseThrow(() ->
                new IllegalArgumentException("User account not found.")
        );

        return assessmentRepository
                .findByUser_IdOrderByStartedAtDesc(user.getId())
                .stream()
                .map(assessment -> new AssessmentHistoryResponse(
                        assessment.getId(),
                        assessment.getAssessmentCode(),
                        assessment.getCategory().getName(),
                        assessment.getStatus(),
                        assessment.getOverallRiskLevel(),
                        assessment.getStartedAt(),
                        assessment.getCompletedAt()
                ))
                .toList();
    }

    private String detectDataType(Object value) {

        if (value == null) {
            return "NULL";
        }

        if (value instanceof Boolean) {
            return "BOOLEAN";
        }

        if (value instanceof Number) {
            return "NUMBER";
        }

        return "TEXT";
    }

    private String formatThreatTitle(String threat) {

        String[] words = threat.toLowerCase(Locale.ROOT).split("_");

        StringBuilder title = new StringBuilder();

        for (String word : words) {

            if (word.isEmpty()) {
                continue;
            }

            if (title.length() > 0) {
                title.append(" ");
            }

            title.append(Character.toUpperCase(word.charAt(0)));

            if (word.length() > 1) {
                title.append(word.substring(1));
            }
        }

        return title.toString();
    }

    // ===================================================
    // CHANGE C: helper methods for descriptive findings
    // ===================================================

    private String buildThreatDescription(
            String threat,
            Map<String, Object> facts) {

        String normalized = threat.toLowerCase(Locale.ROOT);

        List<String> warningSigns = new ArrayList<>();

        if (isTrue(facts, "unknown_sender")) {
            warningSigns.add("the message came from an unknown sender");
        }

        if (isTrue(facts, "urgent_language")) {
            warningSigns.add("the message uses urgent or pressuring language");
        }

        if (isTrue(facts, "requests_password")) {
            warningSigns.add("the message requests your password");
        }

        if (isTrue(facts, "requests_sensitive_information")) {
            warningSigns.add("the message requests sensitive personal information");
        }

        if (normalized.contains("message")
                || normalized.contains("phishing")) {

            String description =
                    "The message you described has characteristics commonly "
                    + "associated with phishing attempts.";

            if (!warningSigns.isEmpty()) {
                description += " Your answers indicate that "
                        + String.join(", ", warningSigns) + ".";
            }

            description += " These tactics may be used to trick people "
                    + "into revealing passwords, financial details or other "
                    + "private information.";

            description += " Treat the message with caution until its "
                    + "authenticity has been independently verified.";

            return description;
        }

        String description =
                "CyberShield identified a possible "
                + formatThreatTitle(threat).toLowerCase(Locale.ROOT)
                + " security threat based on your answers.";

        if (!warningSigns.isEmpty()) {
            description += " The warning signs reported include "
                    + String.join(", ", warningSigns) + ".";
        }

        description += " These indicators deserve attention, but they "
                + "do not independently confirm that an attack has occurred.";

        return description;
    }

    private boolean isTrue(
            Map<String, Object> facts,
            String key) {

        Object value = facts.get(key);

        if (value instanceof Boolean booleanValue) {
            return booleanValue;
        }

        return value != null
                && "true".equalsIgnoreCase(value.toString());
    }
}