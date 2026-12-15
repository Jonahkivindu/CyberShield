package com.cybershield.service.ai;

import com.cybershield.config.AiProperties;
import com.cybershield.dto.AiAnalysisResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.http.HttpClient;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Calls the Google Gemini free-tier REST API to produce contextual security analysis.
 */
@Component
public class GeminiAiProvider implements AiAnalysisProvider {

    public static final String PROVIDER_NAME = "GEMINI";
    private static final Logger log = LoggerFactory.getLogger(GeminiAiProvider.class);

    private final AiProperties aiProperties;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public GeminiAiProvider(AiProperties aiProperties, ObjectMapper objectMapper) {
        this.aiProperties = aiProperties;
        this.objectMapper = objectMapper;

        Duration timeout = Duration.ofSeconds(Math.max(3, aiProperties.getTimeoutSeconds()));
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(timeout)
                .build();

        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(timeout);

        this.restClient = RestClient.builder()
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public boolean isAvailable() {
        return aiProperties.isEnabled()
                && "gemini".equalsIgnoreCase(aiProperties.getProvider())
                && aiProperties.getGemini().getApiKey() != null
                && !aiProperties.getGemini().getApiKey().isBlank();
    }

    @Override
    public AiAnalysisResponse analyze(AiAnalysisContext context) {
        if (!isAvailable()) {
            throw new IllegalStateException("Gemini AI provider is not configured.");
        }

        String model = aiProperties.getGemini().getModel();
        String baseUrl = stripTrailingSlash(aiProperties.getGemini().getBaseUrl());
        String endpoint = String.format("%s/models/%s:generateContent", baseUrl, model);

        Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                        Map.of(
                                "role", "user",
                                "parts", List.of(Map.of("text", buildPrompt(context)))
                        )
                ),
                "generationConfig", Map.of(
                        "temperature", 0.3,
                        "responseMimeType", "application/json"
                )
        );

        String rawResponse = restClient.post()
                .uri(endpoint)
                .header("x-goog-api-key", aiProperties.getGemini().getApiKey().trim())
                .contentType(MediaType.APPLICATION_JSON)
                .body(requestBody)
                .retrieve()
                .body(String.class);

        return parseGeminiResponse(rawResponse, model);
    }

    private String buildPrompt(AiAnalysisContext context) {
        return """
                You are CyberShield's cybersecurity analyst working alongside a deterministic rule-based expert system.
                Keep your analysis strictly aligned with the rule engine's overallRiskLevel—never downgrade or contradict it.
                Write clear, practical, non-alarmist guidance for an everyday user.

                Assessment context:
                - Category: %s (%s)
                - Rule-Engine Overall Risk Level: %s
                - Submitted Answers/Facts: %s
                - Detected Threats: %s
                - Matched Rule Explanations: %s
                - Rule-Base Recommendations: %s

                Return ONLY valid JSON with this exact schema:
                {
                  "executiveSummary": "2-3 concise plain-English sentences summarizing the posture and key takeaway.",
                  "riskExplanation": "2-3 sentences explaining why the reported facts and threats create this level of risk.",
                  "prioritizedActions": ["3 to 5 concrete, ordered remediation steps tailored to the answers"],
                  "preventiveTips": ["2 to 3 short ongoing security habits for this category"]
                }
                """.formatted(
                safeValue(context.categoryName()),
                safeValue(context.categoryCode()),
                safeValue(context.overallRiskLevel()),
                context.facts(),
                context.detectedThreats(),
                context.matchedRuleExplanations(),
                context.ruleRecommendations()
        );
    }

    private AiAnalysisResponse parseGeminiResponse(String rawResponse, String model) {
        if (rawResponse == null || rawResponse.isBlank()) {
            throw new IllegalStateException("Empty response from Gemini API.");
        }

        try {
            JsonNode root = objectMapper.readTree(rawResponse);
            JsonNode textNode = root.path("candidates")
                    .path(0)
                    .path("content")
                    .path("parts")
                    .path(0)
                    .path("text");

            if (textNode.isMissingNode() || textNode.asString("").isBlank()) {
                throw new IllegalStateException("Gemini response missing candidate text.");
            }

            String cleanedJson = stripMarkdownFences(textNode.asString(""));
            JsonNode payload = objectMapper.readTree(cleanedJson);

            String executiveSummary = payload.path("executiveSummary").asString("").trim();
            String riskExplanation = payload.path("riskExplanation").asString("").trim();
            List<String> prioritizedActions = readStringArray(payload.path("prioritizedActions"));
            List<String> preventiveTips = readStringArray(payload.path("preventiveTips"));

            if (executiveSummary.isEmpty() || riskExplanation.isEmpty()) {
                throw new IllegalStateException("Gemini JSON missing required summary fields.");
            }

            return new AiAnalysisResponse(
                    PROVIDER_NAME,
                    model,
                    false,
                    executiveSummary,
                    riskExplanation,
                    prioritizedActions,
                    preventiveTips,
                    LocalDateTime.now()
            );
        } catch (Exception ex) {
            log.warn("Failed to parse Gemini AI response: {}", ex.getMessage());
            throw new IllegalStateException("Unable to parse Gemini AI response.", ex);
        }
    }

    private List<String> readStringArray(JsonNode arrayNode) {
        List<String> items = new ArrayList<>();
        if (arrayNode != null && arrayNode.isArray()) {
            for (JsonNode item : arrayNode) {
                String value = item.asString("").trim();
                if (!value.isEmpty()) {
                    items.add(value);
                }
            }
        }
        return items;
    }

    private String stripMarkdownFences(String text) {
        String trimmed = text.trim();
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            if (firstNewline > 0) {
                trimmed = trimmed.substring(firstNewline + 1);
            }
            if (trimmed.endsWith("```")) {
                trimmed = trimmed.substring(0, trimmed.length() - 3);
            }
        }
        return trimmed.trim();
    }

    private String stripTrailingSlash(String url) {
        if (url == null) {
            return "";
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    private String safeValue(String value) {
        return value == null || value.isBlank() ? "N/A" : value;
    }
}
