
package com.cybershield.service;

import com.cybershield.dto.AdminRecommendationResponse;
import com.cybershield.dto.RecommendationRequest;
import com.cybershield.entity.AuditLog;
import com.cybershield.entity.Recommendation;
import com.cybershield.entity.User;
import com.cybershield.repository.AuditLogRepository;
import com.cybershield.repository.RecommendationRepository;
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
public class RecommendationManagementService {

    private final RecommendationRepository recommendationRepository;
    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    public RecommendationManagementService(
            RecommendationRepository recommendationRepository,
            AuditLogRepository auditLogRepository,
            UserRepository userRepository) {

        this.recommendationRepository = recommendationRepository;
        this.auditLogRepository = auditLogRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<AdminRecommendationResponse> getAllRecommendations() {

        return recommendationRepository.findAllByOrderByTitleAsc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public AdminRecommendationResponse createRecommendation(
            RecommendationRequest request) {

        String code = normalizeCode(request.code());

        if (recommendationRepository.findByCode(code).isPresent()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A recommendation with this code already exists."
            );
        }

        Recommendation recommendation = new Recommendation();

        recommendation.setCode(code);
        recommendation.setTitle(request.title().trim());
        recommendation.setDescription(request.description().trim());
        recommendation.setActionSteps(request.actionSteps().trim());
        recommendation.setIsActive(true);

        Recommendation saved = recommendationRepository.save(recommendation);

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("recommendationCode", saved.getCode());
        details.put("title", saved.getTitle());
        details.put("status", "ACTIVE");

        saveAuditLog("CREATE", saved.getId(), details);

        return toResponse(saved);
    }

    public AdminRecommendationResponse updateRecommendation(
            Long id,
            RecommendationRequest request) {

        Recommendation recommendation = recommendationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Recommendation not found."
                ));

        String previousCode = recommendation.getCode();
        String previousTitle = recommendation.getTitle();
        String previousDescription = recommendation.getDescription();

        String code = normalizeCode(request.code());

        recommendationRepository.findByCode(code).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Another recommendation already uses this code."
                );
            }
        });

        recommendation.setCode(code);
        recommendation.setTitle(request.title().trim());
        recommendation.setDescription(request.description().trim());
        recommendation.setActionSteps(request.actionSteps().trim());

        Recommendation saved = recommendationRepository.save(recommendation);

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("previousCode", previousCode);
        details.put("newCode", saved.getCode());
        details.put("previousTitle", previousTitle);
        details.put("newTitle", saved.getTitle());
        details.put("previousDescription", previousDescription);
        details.put("newDescription", saved.getDescription());

        saveAuditLog("UPDATE", saved.getId(), details);

        return toResponse(saved);
    }

    public AdminRecommendationResponse updateRecommendationStatus(
            Long id,
            boolean active) {

        Recommendation recommendation = recommendationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Recommendation not found."
                ));

        boolean previousStatus =
                Boolean.TRUE.equals(recommendation.getIsActive());

        recommendation.setIsActive(active);

        Recommendation saved = recommendationRepository.save(recommendation);

        if (previousStatus != active) {

            Map<String, Object> details = new LinkedHashMap<>();
            details.put("recommendationCode", saved.getCode());
            details.put("recommendationTitle", saved.getTitle());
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
        auditLog.setEntityType("RECOMMENDATION");
        auditLog.setEntityId(entityId);
        auditLog.setDetails(details);

        auditLogRepository.save(auditLog);
    }

    private String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }

    private AdminRecommendationResponse toResponse(
            Recommendation recommendation) {

        return new AdminRecommendationResponse(
                recommendation.getId(),
                recommendation.getCode(),
                recommendation.getTitle(),
                recommendation.getDescription(),
                recommendation.getActionSteps(),
                recommendation.getIsActive(),
                recommendation.getCreatedAt(),
                recommendation.getUpdatedAt()
        );
    }
}
