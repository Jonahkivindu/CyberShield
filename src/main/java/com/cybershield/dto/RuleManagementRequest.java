
package com.cybershield.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public record RuleManagementRequest(

        @NotNull(message = "Threat category is required")
        Long categoryId,

        @NotBlank(message = "Rule code is required")
        @Size(max = 50)
        String ruleCode,

        @NotBlank(message = "Rule name is required")
        @Size(max = 150)
        String name,

        String description,

        @NotNull(message = "Priority is required")
        @Min(value = 1, message = "Priority must be at least 1")
        Integer priority,

        @NotEmpty(message = "At least one condition is required")
        @Valid
        List<ConditionRequest> conditions,

        @NotEmpty(message = "At least one conclusion is required")
        @Valid
        List<ConclusionRequest> conclusions,

        List<Long> recommendationIds

) {

    public record ConditionRequest(

            @NotNull
            @Min(1)
            Integer conditionGroup,

            @NotBlank
            @Size(max = 100)
            String factKey,

            @NotBlank
            String operator,

            @NotNull
            String expectedValue

    ) {
    }

    public record ConclusionRequest(

            @NotBlank
            @Size(max = 50)
            String conclusionType,

            @NotBlank
            String conclusionValue,

            String riskLevel

    ) {
    }
}
