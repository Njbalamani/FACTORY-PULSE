package com.factorypulse.audit.dto;

import com.factorypulse.audit.entity.AuditLog;

import java.time.Instant;

public final class AuditDtos {

    private AuditDtos() {
    }

    public record AuditResponse(
            Long id,
            String username,
            String action,
            String entityType,
            String entityId,
            String details,
            String ipAddress,
            String httpMethod,
            String path,
            Integer statusCode,
            Long durationMs,
            Instant createdAt
    ) {
        public static AuditResponse from(AuditLog log) {
            return new AuditResponse(log.getId(), log.getUsername(), log.getAction(), log.getEntityType(),
                    log.getEntityId(), log.getDetails(), log.getIpAddress(), log.getHttpMethod(), log.getPath(),
                    log.getStatusCode(), log.getDurationMs(), log.getCreatedAt());
        }
    }
}
