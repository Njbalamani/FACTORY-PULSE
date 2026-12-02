package com.factorypulse.audit.entity;

import com.factorypulse.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "audit_logs",
        indexes = {
                @Index(name = "idx_audit_username", columnList = "username"),
                @Index(name = "idx_audit_created", columnList = "created_at"),
                @Index(name = "idx_audit_action", columnList = "action")
        })
public class AuditLog extends BaseEntity {

    @Column(length = 100)
    private String username;

    @Column(nullable = false, length = 80)
    private String action;

    @Column(name = "entity_type", length = 80)
    private String entityType;

    @Column(name = "entity_id", length = 60)
    private String entityId;

    @Column(length = 1000)
    private String details;

    @Column(name = "ip_address", length = 60)
    private String ipAddress;

    @Column(name = "http_method", length = 10)
    private String httpMethod;

    @Column(length = 300)
    private String path;

    private Integer statusCode;

    @Column(name = "duration_ms")
    private Long durationMs;
}
