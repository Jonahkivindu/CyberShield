package com.cybershield.service;

import com.cybershield.dto.AuditLogResponse;
import com.cybershield.entity.AuditLog;
import com.cybershield.repository.AuditLogRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> getAuditLogs(
            String search,
            String action,
            String entityType
    ) {
        return auditLogRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .filter(log -> matchesSearch(log, search))
                .filter(log -> matchesValue(log.getAction(), action))
                .filter(log -> matchesValue(log.getEntityType(), entityType))
                .map(this::toResponse)
                .toList();
    }

    private boolean matchesSearch(AuditLog log, String search) {

        if (search == null || search.isBlank()) {
            return true;
        }

        String keyword = search.toLowerCase(Locale.ROOT);

        String userName = "";

        if (log.getUser() != null) {
            userName = (
                    log.getUser().getFirstName() + " " +
                    log.getUser().getLastName()
            );
        }

        String userEmail = log.getUser() != null
                ? log.getUser().getEmail()
                : "";

        String details = log.getDetails() != null
                ? log.getDetails().toString()
                : "";

        return contains(userName, keyword)
                || contains(userEmail, keyword)
                || contains(log.getAction(), keyword)
                || contains(log.getEntityType(), keyword)
                || contains(details, keyword)
                || contains(
                    log.getEntityId() == null
                            ? ""
                            : log.getEntityId().toString(),
                    keyword
                );
    }

    private boolean matchesValue(String actual, String filter) {

        if (filter == null || filter.isBlank()) {
            return true;
        }

        return actual != null &&
                actual.equalsIgnoreCase(filter.trim());
    }

    private boolean contains(String value, String keyword) {
        return value != null &&
                value.toLowerCase(Locale.ROOT).contains(keyword);
    }

    private AuditLogResponse toResponse(AuditLog log) {

        String userName = "System";

        String userEmail = "N/A";

        if (log.getUser() != null) {
            userName = log.getUser().getFirstName()
                    + " "
                    + log.getUser().getLastName();

            userEmail = log.getUser().getEmail();
        }

        return new AuditLogResponse(
                log.getId(),
                userName,
                userEmail,
                log.getAction(),
                log.getEntityType(),
                log.getEntityId(),
                log.getDetails(),
                log.getCreatedAt()
        );
    }
}