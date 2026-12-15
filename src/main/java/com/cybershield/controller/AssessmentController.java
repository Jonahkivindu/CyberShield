package com.cybershield.controller;

import com.cybershield.dto.AiAnalysisResponse;
import com.cybershield.dto.AssessmentDetailResponse;
import com.cybershield.dto.AssessmentHistoryResponse;
import com.cybershield.dto.AssessmentSubmissionRequest;
import com.cybershield.dto.AssessmentSubmissionResponse;
import com.cybershield.service.assessment.AssessmentService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/user/assessments")
public class AssessmentController {

    private final AssessmentService assessmentService;

    public AssessmentController(AssessmentService assessmentService) {
        this.assessmentService = assessmentService;
    }

    @PostMapping
    public ResponseEntity<AssessmentSubmissionResponse> submitAssessment(
            @RequestBody AssessmentSubmissionRequest request,
            Authentication authentication) {

        AssessmentSubmissionResponse response =
                assessmentService.submitAssessment(
                        authentication.getName(),
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping
    public ResponseEntity<List<AssessmentHistoryResponse>> getAssessmentHistory(
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                assessmentService.getAssessmentHistory(
                        authentication.getName()
                )
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<AssessmentDetailResponse> getAssessmentDetails(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                assessmentService.getAssessmentDetails(
                        authentication.getName(),
                        id
                )
        );
    }

    @PostMapping("/{id}/ai-analysis")
    public ResponseEntity<AiAnalysisResponse> regenerateAiAnalysis(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                assessmentService.regenerateAiAnalysis(
                        authentication.getName(),
                        id
                )
        );
    }
}