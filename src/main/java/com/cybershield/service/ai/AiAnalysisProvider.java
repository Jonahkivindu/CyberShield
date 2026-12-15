package com.cybershield.service.ai;

import com.cybershield.dto.AiAnalysisResponse;

/**
 * Generates contextual cybersecurity insights alongside the deterministic rule engine.
 */
public interface AiAnalysisProvider {

    boolean isAvailable();

    AiAnalysisResponse analyze(AiAnalysisContext context);
}
