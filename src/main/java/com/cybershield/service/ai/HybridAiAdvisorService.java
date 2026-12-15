package com.cybershield.service.ai;

import com.cybershield.dto.AiAnalysisResponse;
import com.cybershield.entity.Assessment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.util.Collections;
import java.util.List;

/**
 * Coordinates Gemini free-tier AI analysis with automatic fallback to the offline heuristic advisor.
 */
@Service
public class HybridAiAdvisorService {

    private static final Logger log = LoggerFactory.getLogger(HybridAiAdvisorService.class);

    private final GeminiAiProvider geminiAiProvider;
    private final OfflineHeuristicAiProvider offlineFallbackProvider;
    private final ObjectMapper objectMapper;

    public HybridAiAdvisorService(
            GeminiAiProvider geminiAiProvider,
            OfflineHeuristicAiProvider offlineFallbackProvider,
            ObjectMapper objectMapper) {
        this.geminiAiProvider = geminiAiProvider;
        this.offlineFallbackProvider = offlineFallbackProvider;
        this.objectMapper = objectMapper;
    }

    public AiAnalysisResponse analyze(AiAnalysisContext context) {
        if (geminiAiProvider.isAvailable()) {
            try {
                return geminiAiProvider.analyze(context);
            } catch (Exception ex) {
                log.warn("Gemini AI call failed ({}); falling back to offline advisor.", ex.getMessage());
            }
        }

        return offlineFallbackProvider.analyze(context);
    }

    public void applyToAssessment(Assessment assessment, AiAnalysisResponse analysis) {
        if (assessment == null || analysis == null) {
            return;
        }

        assessment.setAiProvider(analysis.provider());
        assessment.setAiModel(analysis.model());
        assessment.setAiFallbackUsed(analysis.fallbackUsed());
        assessment.setAiSummary(analysis.executiveSummary());
        assessment.setAiRiskExplanation(analysis.riskExplanation());
        assessment.setAiActionPlan(serializeList(analysis.prioritizedActions()));
        assessment.setAiPreventiveTips(serializeList(analysis.preventiveTips()));
        assessment.setAiGeneratedAt(analysis.generatedAt());
    }

    public AiAnalysisResponse extractFromAssessment(Assessment assessment) {
        if (assessment == null || assessment.getAiSummary() == null || assessment.getAiSummary().isBlank()) {
            return null;
        }

        return new AiAnalysisResponse(
                assessment.getAiProvider(),
                assessment.getAiModel(),
                Boolean.TRUE.equals(assessment.getAiFallbackUsed()),
                assessment.getAiSummary(),
                assessment.getAiRiskExplanation(),
                deserializeList(assessment.getAiActionPlan()),
                deserializeList(assessment.getAiPreventiveTips()),
                assessment.getAiGeneratedAt()
        );
    }

    private String serializeList(List<String> items) {
        if (items == null || items.isEmpty()) {
            return "[]";
        }
        return objectMapper.writeValueAsString(items);
    }

    private List<String> deserializeList(String raw) {
        if (raw == null || raw.isBlank()) {
            return Collections.emptyList();
        }
        try {
            return objectMapper.readValue(raw, new TypeReference<List<String>>() {});
        } catch (Exception ex) {
            return List.of(raw);
        }
    }
}
