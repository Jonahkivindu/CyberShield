package com.cybershield.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RecommendationRequest(

        @NotBlank(message = "Recommendation code is required")
        @Size(max = 50)
        String code,

        @NotBlank(message = "Recommendation title is required")
        @Size(max = 150)
        String title,

        @NotBlank(message = "Description is required")
        String description,

        @NotBlank(message = "Action steps are required")
        String actionSteps

) {
}