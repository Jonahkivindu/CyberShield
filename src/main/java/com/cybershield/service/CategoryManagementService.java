
package com.cybershield.service;

import com.cybershield.dto.AdminCategoryResponse;
import com.cybershield.dto.CategoryRequest;
import com.cybershield.entity.AuditLog;
import com.cybershield.entity.ThreatCategory;
import com.cybershield.entity.User;
import com.cybershield.repository.AuditLogRepository;
import com.cybershield.repository.ThreatCategoryRepository;
import com.cybershield.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@Transactional
public class CategoryManagementService {

    private final ThreatCategoryRepository categoryRepository;
    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    public CategoryManagementService(
            ThreatCategoryRepository categoryRepository,
            AuditLogRepository auditLogRepository,
            UserRepository userRepository) {

        this.categoryRepository = categoryRepository;
        this.auditLogRepository = auditLogRepository;
        this.userRepository = userRepository;
    }

    public List<AdminCategoryResponse> getAllCategories() {

        return categoryRepository.findAllByOrderByNameAsc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public AdminCategoryResponse createCategory(CategoryRequest request) {

        String code = normalizeCode(request.code());
        String name = request.name().trim();

        if (categoryRepository.existsByCodeIgnoreCase(code)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A category with this code already exists."
            );
        }

        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A category with this name already exists."
            );
        }

        ThreatCategory category = new ThreatCategory();

        category.setCode(code);
        category.setName(name);
        category.setDescription(request.description());
        category.setIsActive(true);

        ThreatCategory saved = categoryRepository.save(category);

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("categoryCode", saved.getCode());
        details.put("categoryName", saved.getName());
        details.put("status", "ACTIVE");

        saveAuditLog("CREATE", saved.getId(), details);

        return toResponse(saved);
    }

    public AdminCategoryResponse updateCategory(
            Long id, CategoryRequest request) {

        ThreatCategory category = findCategory(id);

        String previousCode = category.getCode();
        String previousName = category.getName();
        String previousDescription = category.getDescription();

        String code = normalizeCode(request.code());
        String name = request.name().trim();

        if (!category.getCode().equalsIgnoreCase(code)
                && categoryRepository.existsByCodeIgnoreCase(code)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Another category already uses this code."
            );
        }

        if (!category.getName().equalsIgnoreCase(name)
                && categoryRepository.existsByNameIgnoreCase(name)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Another category already uses this name."
            );
        }

        category.setCode(code);
        category.setName(name);
        category.setDescription(request.description());

        ThreatCategory saved = categoryRepository.save(category);

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("categoryName", saved.getName());
        details.put("previousCode", previousCode);
        details.put("newCode", saved.getCode());
        details.put("previousName", previousName);
        details.put("newName", saved.getName());
        details.put("previousDescription", previousDescription);
        details.put("newDescription", saved.getDescription());

        saveAuditLog("UPDATE", saved.getId(), details);

        return toResponse(saved);
    }

    public AdminCategoryResponse updateCategoryStatus(
            Long id, Boolean active) {

        if (active == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Active status is required."
            );
        }

        ThreatCategory category = findCategory(id);

        boolean previousStatus = Boolean.TRUE.equals(category.getIsActive());

        category.setIsActive(active);

        ThreatCategory saved = categoryRepository.save(category);

        if (previousStatus != active) {

            Map<String, Object> details = new LinkedHashMap<>();
            details.put("categoryCode", saved.getCode());
            details.put("categoryName", saved.getName());
            details.put(
                    "previousStatus",
                    previousStatus ? "ACTIVE" : "INACTIVE"
            );
            details.put(
                    "newStatus",
                    active ? "ACTIVE" : "INACTIVE"
            );

            saveAuditLog("UPDATE", saved.getId(), details);
        }

        return toResponse(saved);
    }

    private void saveAuditLog(
            String action,
            Long entityId,
            Map<String, Object> details) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getName() == null
                || authentication.getName().isBlank()) {

            throw new IllegalStateException(
                    "Unable to identify the administrator for audit logging."
            );
        }

        String administratorEmail = authentication.getName();

        User administrator = userRepository.findByEmail(
                administratorEmail.trim().toLowerCase(Locale.ROOT)
        ).orElseThrow(() -> new IllegalStateException(
                "Administrator account not found for audit logging."
        ));

        AuditLog auditLog = new AuditLog();

        auditLog.setUser(administrator);
        auditLog.setAction(action);
        auditLog.setEntityType("THREAT_CATEGORY");
        auditLog.setEntityId(entityId);
        auditLog.setDetails(details);

        auditLogRepository.save(auditLog);
    }

    private ThreatCategory findCategory(Long id) {

        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Threat category not found."
                ));
    }

    private String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }

    private AdminCategoryResponse toResponse(ThreatCategory category) {

        return new AdminCategoryResponse(
                category.getId(),
                category.getCode(),
                category.getName(),
                category.getDescription(),
                category.getIsActive(),
                category.getCreatedAt(),
                category.getUpdatedAt()
        );
    }
}
