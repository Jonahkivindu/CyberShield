package com.cybershield.service.ai;

import com.cybershield.dto.AiAnalysisResponse;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Deterministic, zero-cost local AI fallback advisor used when external AI is unconfigured or unavailable.
 */
@Component
public class OfflineHeuristicAiProvider implements AiAnalysisProvider {

    public static final String PROVIDER_NAME = "OFFLINE_HEURISTIC";
    public static final String MODEL_NAME = "cybershield-advisor-v1";

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public AiAnalysisResponse analyze(AiAnalysisContext context) {
        String risk = normalizeRisk(context.overallRiskLevel());
        String category = context.categoryCode() != null
                ? context.categoryCode().trim().toUpperCase(Locale.ROOT)
                : "GENERAL";
        String categoryLabel = context.categoryName() != null && !context.categoryName().isBlank()
                ? context.categoryName()
                : formatLabel(category);

        List<String> indicators = extractPositiveIndicators(context.facts());
        String executiveSummary = buildExecutiveSummary(categoryLabel, risk, context.detectedThreats(), indicators);
        String riskExplanation = buildRiskExplanation(category, risk, indicators, context.matchedRuleExplanations());
        List<String> prioritizedActions = buildPrioritizedActions(category, risk, context);
        List<String> preventiveTips = buildPreventiveTips(category);

        return new AiAnalysisResponse(
                PROVIDER_NAME,
                MODEL_NAME,
                true,
                executiveSummary,
                riskExplanation,
                prioritizedActions,
                preventiveTips,
                LocalDateTime.now()
        );
    }

    private String buildExecutiveSummary(
            String categoryLabel,
            String risk,
            List<String> threats,
            List<String> indicators) {

        int threatCount = threats == null ? 0 : threats.size();

        return switch (risk) {
            case "CRITICAL", "HIGH" -> String.format(
                    "CyberShield assessed your %s submission as %s risk with %d threat indicator%s triggered. "
                    + "The reported warning signs (%s) strongly point to active exposure that needs immediate action.",
                    categoryLabel,
                    risk,
                    threatCount,
                    threatCount == 1 ? "" : "s",
                    indicators.isEmpty() ? "elevated rule matches" : String.join(", ", indicators)
            );
            case "MEDIUM" -> String.format(
                    "Your %s assessment shows a MEDIUM risk level (%d potential concern%s flagged). "
                    + "While not immediately critical, the reported signals (%s) increase your likelihood of compromise if left unaddressed.",
                    categoryLabel,
                    threatCount,
                    threatCount == 1 ? "" : "s",
                    indicators.isEmpty() ? "moderate risk factors" : String.join(", ", indicators)
            );
            default -> String.format(
                    "Your %s assessment indicates a LOW risk posture based on the provided answers. "
                    + "No high-severity attack indicators were matched, though maintaining baseline hygiene remains important.",
                    categoryLabel
            );
        };
    }

    private String buildRiskExplanation(
            String category,
            String risk,
            List<String> indicators,
            List<String> matchedRuleExplanations) {

        StringBuilder explanation = new StringBuilder();

        if (!indicators.isEmpty()) {
            explanation.append("Key signals observed in your answers: ")
                    .append(String.join("; ", indicators))
                    .append(". ");
        }

        if (matchedRuleExplanations != null && !matchedRuleExplanations.isEmpty()) {
            explanation.append("Rule-engine context: ")
                    .append(matchedRuleExplanations.get(0));
            if (matchedRuleExplanations.size() > 1) {
                explanation.append(" (and ")
                        .append(matchedRuleExplanations.size() - 1)
                        .append(" additional rule match")
                        .append(matchedRuleExplanations.size() - 1 == 1 ? "" : "es")
                        .append(")");
            }
            explanation.append(". ");
        }

        explanation.append(switch (category) {
            case "PHISHING" -> "Attackers often combine urgency with credential or data requests to bypass careful verification.";
            case "URL_THREAT" -> "Unencrypted HTTP connections and unexpected sensitive data prompts expose traffic to interception and spoofing.";
            case "MALWARE" -> "Executable files from unverified sources can run unauthorized code or install persistent backdoors.";
            case "PASSWORD_SECURITY" -> "Short or predictable passwords are vulnerable to rapid brute-force and credential-stuffing attacks.";
            default -> "Combining deterministic rule checks with your reported context helps prioritize the highest-impact fixes first.";
        });

        if ("LOW".equals(risk) && indicators.isEmpty()) {
            return "Your responses did not match high-risk threat patterns in this category. " + explanation;
        }

        return explanation.toString().trim();
    }

    private List<String> buildPrioritizedActions(
            String category,
            String risk,
            AiAnalysisContext context) {

        Set<String> actions = new LinkedHashSet<>();

        if ("CRITICAL".equals(risk) || "HIGH".equals(risk)) {
            actions.add("Pause before interacting further—do not click links, download attachments, or submit credentials.");
        }

        switch (category) {
            case "PHISHING" -> {
                actions.add("Verify the sender independently through an official website, app, or known phone number—never reply directly.");
                actions.add("If you already entered a password or personal data, change the password immediately and enable multi-factor authentication (MFA).");
            }
            case "URL_THREAT" -> {
                actions.add("Leave any unencrypted (HTTP) page immediately and avoid entering passwords, payment details, or personal records.");
                actions.add("Confirm the exact domain spelling and navigate directly via a trusted bookmark instead of an external link.");
            }
            case "MALWARE" -> {
                actions.add("Do not run or open the untrusted file; quarantine or delete it immediately.");
                actions.add("Run a full scan with an up-to-date antivirus/endpoint security tool and check recent downloads or startup items.");
            }
            case "PASSWORD_SECURITY" -> {
                actions.add("Replace the password with a unique passphrase of at least 14–16 characters mixing letters, numbers, and symbols.");
                actions.add("Enable MFA on the account and ensure this password is not reused on any other service.");
            }
            default -> actions.add("Review the matched threat findings and apply the highest-severity remediation steps first.");
        }

        if (context.ruleRecommendations() != null) {
            for (String recommendation : context.ruleRecommendations()) {
                if (recommendation != null && !recommendation.isBlank()) {
                    actions.add(recommendation.trim());
                }
                if (actions.size() >= 5) {
                    break;
                }
            }
        }

        return new ArrayList<>(actions);
    }

    private List<String> buildPreventiveTips(String category) {
        return switch (category) {
            case "PHISHING" -> List.of(
                    "Enable phishing-resistant MFA (authenticator app or security key) on email and banking accounts.",
                    "Inspect the full sender email domain rather than relying on the display name."
            );
            case "URL_THREAT" -> List.of(
                    "Look for HTTPS and a verified domain before signing in or submitting forms.",
                    "Use a password manager—it will refuse to autofill credentials on spoofed lookalike domains."
            );
            case "MALWARE" -> List.of(
                    "Keep your operating system, browser, and security definitions automatically updated.",
                    "Download software only from official vendor sites or verified app stores."
            );
            case "PASSWORD_SECURITY" -> List.of(
                    "Use a reputable password manager to generate and store unique passwords for every account.",
                    "Monitor your email addresses in breach notification services and rotate compromised credentials promptly."
            );
            default -> List.of(
                    "Keep software updated and apply least-privilege access across accounts.",
                    "Use unique passwords and multi-factor authentication wherever supported."
            );
        };
    }

    private List<String> extractPositiveIndicators(Map<String, Object> facts) {
        List<String> indicators = new ArrayList<>();
        if (facts == null || facts.isEmpty()) {
            return indicators;
        }

        for (Map.Entry<String, Object> entry : facts.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();
            if (key == null || value == null) {
                continue;
            }

            if (isTruthy(value)) {
                indicators.add(formatLabel(key));
            } else if ("password_length".equalsIgnoreCase(key) && isShortPassword(value)) {
                indicators.add("short password length (" + value + " characters)");
            }
        }
        return indicators;
    }

    private boolean isTruthy(Object value) {
        if (value instanceof Boolean b) {
            return b;
        }
        return "true".equalsIgnoreCase(String.valueOf(value).trim());
    }

    private boolean isShortPassword(Object value) {
        try {
            return Integer.parseInt(String.valueOf(value).trim()) < 12;
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    private String normalizeRisk(String riskLevel) {
        if (riskLevel == null || riskLevel.isBlank()) {
            return "LOW";
        }
        return riskLevel.trim().toUpperCase(Locale.ROOT);
    }

    private String formatLabel(String code) {
        return code.toLowerCase(Locale.ROOT).replace('_', ' ');
    }
}
