package com.factorypulse.audit.service;

import com.factorypulse.audit.dto.AuditDtos;
import com.factorypulse.audit.entity.AuditLog;
import com.factorypulse.audit.repository.AuditLogRepository;
import com.factorypulse.common.dto.PageResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class AuditServiceImpl implements AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditServiceImpl(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String action, String entityType, String entityId, String details) {
        try {
            AuditLog auditLog = new AuditLog();
            auditLog.setUsername(currentUsername());
            auditLog.setAction(action);
            auditLog.setEntityType(entityType);
            auditLog.setEntityId(entityId);
            auditLog.setDetails(details);
            auditLogRepository.save(auditLog);
        } catch (Exception ex) {
            log.warn("Could not persist audit event {}: {}", action, ex.getMessage());
        }
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordRequest(String action, String details, String httpMethod, String path,
                              Integer statusCode, long durationMs) {
        try {
            AuditLog auditLog = new AuditLog();
            auditLog.setUsername(currentUsername());
            auditLog.setAction(action);
            auditLog.setDetails(details);
            auditLog.setHttpMethod(httpMethod);
            auditLog.setPath(path);
            auditLog.setStatusCode(statusCode);
            auditLog.setDurationMs(durationMs);
            auditLogRepository.save(auditLog);
        } catch (Exception ex) {
            log.warn("Could not persist request audit: {}", ex.getMessage());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AuditDtos.AuditResponse> search(String search, String username, Pageable pageable) {
        String term = search == null ? "" : search.trim();
        Page<AuditLog> page = auditLogRepository.filter(term, username, pageable);
        return PageResponse.from(page, AuditDtos.AuditResponse::from);
    }

    private String currentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return "system";
        }
        return authentication.getName();
    }
}
