
package com.cybershield.service;

import com.cybershield.dto.AdminUserResponse;
import com.cybershield.entity.AuditLog;
import com.cybershield.entity.User;
import com.cybershield.repository.AuditLogRepository;
import com.cybershield.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class UserManagementService {

    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;

    public UserManagementService(
            UserRepository userRepository,
            AuditLogRepository auditLogRepository) {

        this.userRepository = userRepository;
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional(readOnly = true)
    public List<AdminUserResponse> getUsers(String search) {

        List<User> users;

        if (search == null || search.isBlank()) {
            users = userRepository.findAllUsersWithRoles();
        } else {
            users = userRepository.searchUsers(search.trim());
        }

        return users.stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public AdminUserResponse updateUserStatus(
            Long userId,
            Boolean active,
            String administratorEmail) {

        if (active == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Account status must be provided."
            );
        }

        if (administratorEmail == null || administratorEmail.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Administrator identity could not be verified."
            );
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User account not found."
                ));

        if (!active && user.getEmail().equalsIgnoreCase(
                administratorEmail.trim())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "You cannot deactivate your own administrator account."
            );
        }

        boolean previousStatus = Boolean.TRUE.equals(user.getIsActive());

        user.setIsActive(active);

        User savedUser = userRepository.save(user);

        // Record the status change only when the status actually changes.
        if (previousStatus != active) {
            recordUserStatusChange(
                    savedUser,
                    administratorEmail,
                    previousStatus,
                    active
            );
        }

        return toResponse(savedUser);
    }

    private void recordUserStatusChange(
            User targetUser,
            String administratorEmail,
            boolean previousStatus,
            boolean newStatus) {

        User administrator = userRepository
                .findByEmail(administratorEmail.trim())
                .orElse(null);

        Map<String, Object> details = new LinkedHashMap<>();

        details.put("targetUserName",
                targetUser.getFirstName() + " " + targetUser.getLastName());

        details.put("targetUserEmail", targetUser.getEmail());
        details.put("previousStatus", previousStatus ? "ACTIVE" : "INACTIVE");
        details.put("newStatus", newStatus ? "ACTIVE" : "INACTIVE");

        AuditLog auditLog = new AuditLog();

        auditLog.setUser(administrator);
        auditLog.setAction("UPDATE");
        auditLog.setEntityType("USER");
        auditLog.setEntityId(targetUser.getId());
        auditLog.setDetails(details);

        auditLogRepository.save(auditLog);
    }

    private AdminUserResponse toResponse(User user) {

        List<String> roles = user.getRoles()
                .stream()
                .map(role -> role.getName())
                .sorted()
                .toList();

        return new AdminUserResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getIsActive(),
                roles,
                user.getCreatedAt()
        );
    }
}
