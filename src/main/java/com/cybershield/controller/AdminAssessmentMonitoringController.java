
package com.cybershield.controller;

import com.cybershield.dto.AdminAssessmentResponse;
import com.cybershield.dto.AdminAssessmentSummaryResponse;
import com.cybershield.service.AssessmentMonitoringService;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/assessments")
public class AdminAssessmentMonitoringController {

    private final AssessmentMonitoringService monitoringService;

    public AdminAssessmentMonitoringController(
            AssessmentMonitoringService monitoringService) {
        this.monitoringService = monitoringService;
    }

    @GetMapping
    public List<AdminAssessmentResponse> getAllAssessments(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String riskLevel,
            @RequestParam(required = false) String status) {

        return monitoringService.getAllAssessments(
                search,
                category,
                riskLevel,
                status
        );
    }

    @GetMapping("/summary")
    public AdminAssessmentSummaryResponse getSummary() {
        return monitoringService.getSummary();
    }

    @GetMapping("/{id}")
    public AdminAssessmentResponse getAssessmentDetails(
            @PathVariable Long id) {

        return monitoringService.getAssessmentDetails(id);
    }
}
