package com.factorypulse.production.entity;

import com.factorypulse.common.entity.BaseEntity;
import com.factorypulse.common.enums.ScheduleStatus;
import com.factorypulse.productionlines.entity.ProductionLine;
import com.factorypulse.shifts.entity.Shift;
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
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "production_schedules",
        uniqueConstraints = @UniqueConstraint(name = "uk_schedule_plan_date_shift",
                columnNames = {"production_plan_id", "schedule_date", "shift_id"}),
        indexes = {
                @Index(name = "idx_schedules_date", columnList = "schedule_date"),
                @Index(name = "idx_schedules_line", columnList = "production_line_id"),
                @Index(name = "idx_schedules_status", columnList = "status")
        })
public class ProductionSchedule extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "production_plan_id", nullable = false)
    private ProductionPlan productionPlan;

    @Column(name = "schedule_date", nullable = false)
    private LocalDate scheduleDate;

    @ManyToOne(optional = false)
    @JoinColumn(name = "shift_id", nullable = false)
    private Shift shift;

    @ManyToOne(optional = false)
    @JoinColumn(name = "production_line_id", nullable = false)
    private ProductionLine productionLine;

    @Column(name = "planned_quantity", nullable = false, precision = 14, scale = 3)
    private BigDecimal plannedQuantity;

    @Column(name = "completed_quantity", nullable = false, precision = 14, scale = 3)
    private BigDecimal completedQuantity = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ScheduleStatus status = ScheduleStatus.PLANNED;

    @Column(length = 300)
    private String notes;
}
