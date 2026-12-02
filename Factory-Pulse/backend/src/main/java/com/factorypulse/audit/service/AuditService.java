package com.factorypulse.audit.service;

import com.factorypulse.audit.dto.AuditDtos;
import com.factorypulse.common.dto.PageResponse;
import org.springframework.data.domain.Pageable;

public interface AuditService {

    void record(String action, String entityType, String entityId, String details);

    void recordRequest(String action, String details, String httpMethod, String path,
                       Integer statusCode, long durationMs);

    PageResponse<AuditDtos.AuditResponse> search(String search, String username, Pageable pageable);
}
