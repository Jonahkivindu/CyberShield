
package com.cybershield.controller;

import com.cybershield.service.AdminDashboardService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminDashboardService adminDashboardService;

    public AdminController(AdminDashboardService adminDashboardService) {
        this.adminDashboardService = adminDashboardService;
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard(Authentication authentication) {

        Map<String, Object> response = new HashMap<>();

        response.put("message",
                "Welcome to the CyberShield administrator dashboard");

        response.put("email", authentication.getName());

        response.put("roles", authentication.getAuthorities().stream()
                .map(authority -> authority.getAuthority())
                .collect(Collectors.toList()));

        response.put("access", "ADMINISTRATOR");

        response.putAll(adminDashboardService.getStatistics());

        return response;
    }
}
