
package com.cybershield.controller;

import com.cybershield.dto.AdminRuleResponse;
import com.cybershield.dto.RuleManagementRequest;
import com.cybershield.service.RuleManagementService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/rules")
public class RuleManagementController {

    private final RuleManagementService ruleService;

    public RuleManagementController(
            RuleManagementService ruleService) {
        this.ruleService = ruleService;
    }

    @GetMapping
    public List<AdminRuleResponse> getRules() {
        return ruleService.getAllRules();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminRuleResponse createRule(
            @Valid @RequestBody RuleManagementRequest request) {
        return ruleService.createRule(request);
    }

    @PutMapping("/{id}")
    public AdminRuleResponse updateRule(
            @PathVariable Long id,
            @Valid @RequestBody RuleManagementRequest request) {
        return ruleService.updateRule(id, request);
    }

    @PatchMapping("/{id}/status")
    public AdminRuleResponse updateStatus(
            @PathVariable Long id,
            @RequestParam Boolean active) {
        return ruleService.updateRuleStatus(id, active);
    }
}
