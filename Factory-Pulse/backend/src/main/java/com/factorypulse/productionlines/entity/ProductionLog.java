package com.factorypulse.productionlines.entity;

import com.factorypulse.common.entity.BaseEntity;
import com.factorypulse.common.enums.ProductionSource;
import com.factorypulse.employees.entity.Employee;
import com.factorypulse.machines.entity.Machine;
import com.factorypulse.shifts.entity.Shift;
import com.factorypulse.workorders.entity.WorkOrder;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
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
@Table(name = "production_logs",
        indexes = {
                @Index(name = "idx_prodlog_line", columnList = "production_line_id"),
                @Index(name = "idx_prodlog_order", columnList = "work_order_id"),
                @Index(name = "idx_prodlog_recorded", columnList = "recorded_at"),
                @Index(name = "idx_prodlog_date", columnList = "production_date"),
                @Index(name = "idx_prodlog_shift", columnList = "shift_id")
        })
public class ProductionLog extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "work_order_id", nullable = false)
    private WorkOrder workOrder;

    @ManyToOne(optional = false)
    @JoinColumn(name = "production_line_id", nullable = false)
    private ProductionLine productionLine;

    @ManyToOne
    @JoinColumn(name = "machine_id")
    private Machine machine;

    @ManyToOne
    @JoinColumn(name = "shift_id")
    private Shift shift;

    @Column(name = "production_date", nullable = false)
    private LocalDate productionDate;

    @Column(name = "quantity_produced", nullable = false, precision = 14, scale = 3)
    private BigDecimal quantityProduced;

    @Column(name = "quantity_rejected", nullable = false, precision = 14, scale = 3)
    private BigDecimal quantityRejected = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProductionSource source = ProductionSource.MANUAL;

    @Column(name = "production_speed", precision = 12, scale = 2)
    private BigDecimal productionSpeed;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt = Instant.now();

    @ManyToOne
    @JoinColumn(name = "recorded_by_id")
    private Employee recordedBy;
}
