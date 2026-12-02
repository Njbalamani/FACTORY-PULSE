package com.factorypulse.workorders.entity;

import com.factorypulse.common.entity.BaseEntity;
import com.factorypulse.common.enums.Priority;
import com.factorypulse.common.enums.WorkOrderStatus;
import com.factorypulse.employees.entity.Employee;
import com.factorypulse.production.entity.Product;
import com.factorypulse.production.entity.ProductionPlan;
import com.factorypulse.productionlines.entity.ProductionLine;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "work_orders",
        uniqueConstraints = @UniqueConstraint(name = "uk_work_orders_number", columnNames = "order_number"),
        indexes = {
                @Index(name = "idx_work_orders_number", columnList = "order_number"),
                @Index(name = "idx_work_orders_status", columnList = "status"),
                @Index(name = "idx_work_orders_priority", columnList = "priority"),
                @Index(name = "idx_work_orders_line", columnList = "production_line_id"),
                @Index(name = "idx_work_orders_plan", columnList = "production_plan_id"),
                @Index(name = "idx_work_orders_dates", columnList = "planned_start,planned_end")
        })
public class WorkOrder extends BaseEntity {

    @Column(name = "order_number", nullable = false, length = 40)
    private String orderNumber;

    @ManyToOne(optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(optional = false)
    @JoinColumn(name = "production_line_id", nullable = false)
    private ProductionLine productionLine;

    @ManyToOne
    @JoinColumn(name = "production_plan_id")
    private ProductionPlan productionPlan;

    @Column(name = "planned_quantity", nullable = false, precision = 14, scale = 3)
    private BigDecimal plannedQuantity;

    @Column(name = "completed_quantity", nullable = false, precision = 14, scale = 3)
    private BigDecimal completedQuantity = BigDecimal.ZERO;

    @Column(name = "rejected_quantity", nullable = false, precision = 14, scale = 3)
    private BigDecimal rejectedQuantity = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Priority priority = Priority.MEDIUM;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private WorkOrderStatus status = WorkOrderStatus.DRAFT;

    @Column(name = "planned_start", nullable = false)
    private LocalDate plannedStart;

    @Column(name = "planned_end", nullable = false)
    private LocalDate plannedEnd;

    @Column(name = "actual_start")
    private Instant actualStart;

    @Column(name = "actual_end")
    private Instant actualEnd;

    @ManyToOne
    @JoinColumn(name = "supervisor_id")
    private Employee supervisor;

    @ManyToOne
    @JoinColumn(name = "operator_id")
    private Employee operator;

    @Column(length = 500)
    private String notes;

    @OneToMany(mappedBy = "workOrder", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<WorkOrderMaterial> materials = new ArrayList<>();

    public BigDecimal getRemainingQuantity() {
        BigDecimal remaining = plannedQuantity.subtract(completedQuantity).subtract(rejectedQuantity);
        return remaining.signum() < 0 ? BigDecimal.ZERO : remaining;
    }

    public BigDecimal getCompletionPercentage() {
        if (plannedQuantity == null || plannedQuantity.signum() == 0) {
            return BigDecimal.ZERO;
        }
        return completedQuantity.multiply(BigDecimal.valueOf(100))
                .divide(plannedQuantity, 2, java.math.RoundingMode.HALF_UP);
    }
}
