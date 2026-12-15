package com.cybershield.dto;

import java.time.LocalDateTime;
import java.util.List;

public record AiAnalysisResponse(
        String provider,
        String model,
        boolean fallbackUsed,
        String executiveSummary,
        String riskExplanation,
        List<String> prioritizedActions,
        List<String> preventiveTips,
        LocalDateTime generatedAt
) {
}
