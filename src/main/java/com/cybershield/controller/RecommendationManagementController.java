package com.cybershield.controller;

import com.cybershield.dto.AdminRecommendationResponse;
import com.cybershield.dto.RecommendationRequest;
import com.cybershield.service.RecommendationManagementService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/recommendations")
public class RecommendationManagementController {

    private final RecommendationManagementService service;

    public RecommendationManagementController(
            RecommendationManagementService service) {
        this.service = service;
    }

    @GetMapping
    public List<AdminRecommendationResponse> getAllRecommendations() {
        return service.getAllRecommendations();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminRecommendationResponse createRecommendation(
            @Valid @RequestBody RecommendationRequest request) {
        return service.createRecommendation(request);
    }

    @PutMapping("/{id}")
    public AdminRecommendationResponse updateRecommendation(
            @PathVariable Long id,
            @Valid @RequestBody RecommendationRequest request) {
        return service.updateRecommendation(id, request);
    }

    @PatchMapping("/{id}/status")
    public AdminRecommendationResponse updateStatus(
            @PathVariable Long id,
            @RequestParam boolean active) {
        return service.updateRecommendationStatus(id, active);
    }
}