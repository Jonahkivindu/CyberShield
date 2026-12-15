
package com.cybershield.controller;

import com.cybershield.dto.AdminUserResponse;
import com.cybershield.service.UserManagementService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/users")
public class UserManagementController {

    private final UserManagementService userManagementService;

    public UserManagementController(
            UserManagementService userManagementService) {
        this.userManagementService = userManagementService;
    }

    @GetMapping
    public List<AdminUserResponse> getUsers(
            @RequestParam(required = false) String search) {

        return userManagementService.getUsers(search);
    }

    @PatchMapping("/{id}/status")
    public Map<String, Object> updateUserStatus(
            @PathVariable Long id,
            @RequestParam Boolean active,
            Authentication authentication) {

        AdminUserResponse user =
                userManagementService.updateUserStatus(
                        id,
                        active,
                        authentication.getName()
                );

        return Map.of(
                "message", active
                        ? "User account activated successfully."
                        : "User account deactivated successfully.",
                "user", user
        );
    }
}
