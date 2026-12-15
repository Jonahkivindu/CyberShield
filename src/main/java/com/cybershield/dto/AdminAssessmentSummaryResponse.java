
package com.cybershield.dto;

public record AdminAssessmentSummaryResponse(
    long totalAssessments,
    long completedAssessments,
    long inProgressAssessments,
    long highRiskAssessments,
    long criticalRiskAssessments
) {}
