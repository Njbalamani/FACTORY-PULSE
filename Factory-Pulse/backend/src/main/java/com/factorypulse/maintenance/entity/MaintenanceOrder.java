package com.factorypulse.maintenance.entity;

import com.factorypulse.common.entity.BaseEntity;
import com.factorypulse.common.enums.MaintenanceStatus;
import com.factorypulse.common.enums.MaintenanceType;
import com.factorypulse.common.enums.Priority;
import com.factorypulse.employees.entity.Employee;
import com.factorypulse.machines.entity.Machine;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "maintenance_orders",
        uniqueConstraints = @UniqueConstraint(name = "uk_maintenance_order_number", columnNames = "order_number"),
        indexes = {
                @Index(name = "idx_maint_number", columnList = "order_number"),
                @Index(name = "idx_maint_machine", columnList = "machine_id"),
                @Index(name = "idx_maint_status", columnList = "status"),
                @Index(name = "idx_maint_scheduled", columnList = "scheduled_date")
        })
public class MaintenanceOrder extends BaseEntity {

    @Column(name = "order_number", nullable = false, length = 40)
    private String orderNumber;

    @ManyToOne(optional = false)
    @JoinColumn(name = "machine_id", nullable = false)
    private Machine machine;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MaintenanceType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Priority priority = Priority.MEDIUM;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MaintenanceStatus status = MaintenanceStatus.SCHEDULED;

    @ManyToOne
    @JoinColumn(name = "assigned_to_id")
    private Employee assignedTo;

    @Column(nullable = false, length = 500)
    private String description;

    @Column(name = "scheduled_date", nullable = false)
    private LocalDate scheduledDate;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "downtime_minutes")
    private Long downtimeMinutes;

    @Column(precision = 12, scale = 2)
    private BigDecimal cost;

    @Column(length = 1000)
    private String resolution;

    @Column(length = 500)
    private String notes;
}
