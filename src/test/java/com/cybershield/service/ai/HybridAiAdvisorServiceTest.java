package com.cybershield.service.ai;

import com.cybershield.config.AiProperties;
import com.cybershield.dto.AiAnalysisResponse;
import com.cybershield.entity.Assessment;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class HybridAiAdvisorServiceTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final OfflineHeuristicAiProvider offlineProvider = new OfflineHeuristicAiProvider();

    @Test
    void fallsBackToOfflineAdvisorWhenGeminiIsUnconfigured() {
        AiProperties properties = new AiProperties();
        properties.setEnabled(true);
        properties.getGemini().setApiKey("");

        GeminiAiProvider geminiProvider = new GeminiAiProvider(properties, objectMapper);
        HybridAiAdvisorService service = new HybridAiAdvisorService(
                geminiProvider,
                offlineProvider,
                objectMapper
        );

        AiAnalysisContext context = new AiAnalysisContext(
                "PHISHING",
                "Phishing & Social Engineering",
                "HIGH",
                Map.of("unknown_sender", true, "requests_password", true),
                List.of("PHISHING_CREDENTIAL_HARVESTING"),
                List.of("Matched rule R-01: unknown sender + password request"),
                List.of("Change your password and enable MFA")
        );

        AiAnalysisResponse response = service.analyze(context);

        assertThat(response.provider()).isEqualTo(OfflineHeuristicAiProvider.PROVIDER_NAME);
        assertThat(response.fallbackUsed()).isTrue();
        assertThat(response.executiveSummary()).contains("HIGH risk");
        assertThat(response.riskExplanation()).contains("unknown sender");
        assertThat(response.prioritizedActions()).isNotEmpty();
        assertThat(response.preventiveTips()).isNotEmpty();
    }

    @Test
    void usesGeminiResponseWhenAvailableAndSucceeds() {
        GeminiAiProvider geminiProvider = mock(GeminiAiProvider.class);
        when(geminiProvider.isAvailable()).thenReturn(true);

        AiAnalysisResponse expected = new AiAnalysisResponse(
                GeminiAiProvider.PROVIDER_NAME,
                "gemini-2.5-flash",
                false,
                "Gemini summary.",
                "Gemini explanation.",
                List.of("Step 1", "Step 2"),
                List.of("Tip 1"),
                LocalDateTime.now()
        );
        when(geminiProvider.analyze(any())).thenReturn(expected);

        HybridAiAdvisorService service = new HybridAiAdvisorService(
                geminiProvider,
                offlineProvider,
                objectMapper
        );

        AiAnalysisContext context = new AiAnalysisContext(
                "URL_THREAT",
                "URL Threat",
                "MEDIUM",
                Map.of("uses_http", true),
                List.of("INSECURE_HTTP"),
                List.of("Matched HTTP rule"),
                List.of("Use HTTPS")
        );

        AiAnalysisResponse actual = service.analyze(context);

        assertThat(actual.provider()).isEqualTo(GeminiAiProvider.PROVIDER_NAME);
        assertThat(actual.fallbackUsed()).isFalse();
        assertThat(actual.executiveSummary()).isEqualTo("Gemini summary.");
    }

    @Test
    void fallsBackGracefullyWhenGeminiThrowsException() {
        GeminiAiProvider geminiProvider = mock(GeminiAiProvider.class);
        when(geminiProvider.isAvailable()).thenReturn(true);
        when(geminiProvider.analyze(any())).thenThrow(new IllegalStateException("429 Rate Limit"));

        HybridAiAdvisorService service = new HybridAiAdvisorService(
                geminiProvider,
                offlineProvider,
                objectMapper
        );

        AiAnalysisContext context = new AiAnalysisContext(
                "PASSWORD_SECURITY",
                "Password Security",
                "HIGH",
                Map.of("password_length", 8, "password_is_common", true),
                List.of("WEAK_PASSWORD"),
                List.of("Matched password length < 12"),
                List.of("Use a longer passphrase")
        );

        AiAnalysisResponse actual = service.analyze(context);

        assertThat(actual.provider()).isEqualTo(OfflineHeuristicAiProvider.PROVIDER_NAME);
        assertThat(actual.fallbackUsed()).isTrue();
        assertThat(actual.riskExplanation()).contains("short password length");
    }

    @Test
    void persistsAndExtractsAiAnalysisOnAssessmentEntity() {
        GeminiAiProvider geminiProvider = mock(GeminiAiProvider.class);
        HybridAiAdvisorService service = new HybridAiAdvisorService(
                geminiProvider,
                offlineProvider,
                objectMapper
        );

        AiAnalysisResponse original = new AiAnalysisResponse(
                GeminiAiProvider.PROVIDER_NAME,
                "gemini-2.5-flash",
                false,
                "Summary text",
                "Risk explanation text",
                List.of("Action A", "Action B"),
                List.of("Tip A"),
                LocalDateTime.of(2026, 12, 15, 18, 0)
        );

        Assessment assessment = new Assessment();
        service.applyToAssessment(assessment, original);

        AiAnalysisResponse extracted = service.extractFromAssessment(assessment);

        assertThat(extracted).isNotNull();
        assertThat(extracted.provider()).isEqualTo(GeminiAiProvider.PROVIDER_NAME);
        assertThat(extracted.model()).isEqualTo("gemini-2.5-flash");
        assertThat(extracted.fallbackUsed()).isFalse();
        assertThat(extracted.executiveSummary()).isEqualTo("Summary text");
        assertThat(extracted.riskExplanation()).isEqualTo("Risk explanation text");
        assertThat(extracted.prioritizedActions()).containsExactly("Action A", "Action B");
        assertThat(extracted.preventiveTips()).containsExactly("Tip A");
    }
}
