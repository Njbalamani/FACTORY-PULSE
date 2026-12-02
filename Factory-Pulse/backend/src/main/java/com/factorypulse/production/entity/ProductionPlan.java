package com.factorypulse.production.entity;

import com.factorypulse.common.entity.BaseEntity;
import com.factorypulse.common.enums.PlanStatus;
import com.factorypulse.employees.entity.Employee;
import com.factorypulse.productionlines.entity.ProductionLine;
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
@Table(name = "production_plans",
        uniqueConstraints = @UniqueConstraint(name = "uk_plans_code", columnNames = "plan_code"),
        indexes = {
                @Index(name = "idx_plans_code", columnList = "plan_code"),
                @Index(name = "idx_plans_dates", columnList = "start_date,end_date"),
                @Index(name = "idx_plans_status", columnList = "status")
        })
public class ProductionPlan extends BaseEntity {

    @Column(name = "plan_code", nullable = false, length = 40)
    private String planCode;

    @Column(nullable = false, length = 150)
    private String name;

    @ManyToOne(optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(optional = false)
    @JoinColumn(name = "production_line_id", nullable = false)
    private ProductionLine productionLine;

    @Column(name = "planned_quantity", nullable = false, precision = 14, scale = 3)
    private BigDecimal plannedQuantity;

    @Column(nullable = false)
    private LocalDate startDate;

    @Column(nullable = false)
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PlanStatus status = PlanStatus.DRAFT;

    @ManyToOne
    @JoinColumn(name = "manager_id")
    private Employee manager;

    @Column(length = 500)
    private String notes;

    public BigDecimal getDailyTarget() {
        long days = java.time.temporal.ChronoUnit.DAYS.between(startDate, endDate) + 1;
        return days <= 0 ? plannedQuantity : plannedQuantity.divide(BigDecimal.valueOf(days), 3, java.math.RoundingMode.HALF_UP);
    }
}
