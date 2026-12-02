package com.factorypulse.quality.entity;

import com.factorypulse.common.entity.BaseEntity;
import com.factorypulse.common.enums.DefectCategory;
import com.factorypulse.common.enums.InspectionStatus;
import com.factorypulse.common.enums.InspectionType;
import com.factorypulse.employees.entity.Employee;
import com.factorypulse.production.entity.Product;
import com.factorypulse.workorders.entity.WorkOrder;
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
@Table(name = "inspections",
        uniqueConstraints = @UniqueConstraint(name = "uk_inspections_number", columnNames = "inspection_number"),
        indexes = {
                @Index(name = "idx_inspections_number", columnList = "inspection_number"),
                @Index(name = "idx_inspections_order", columnList = "work_order_id"),
                @Index(name = "idx_inspections_status", columnList = "status"),
                @Index(name = "idx_inspections_scheduled", columnList = "scheduled_date")
        })
public class Inspection extends BaseEntity {

    @Column(name = "inspection_number", nullable = false, length = 40)
    private String inspectionNumber;

    @ManyToOne
    @JoinColumn(name = "work_order_id")
    private WorkOrder workOrder;

    @ManyToOne(optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne
    @JoinColumn(name = "inspector_id")
    private Employee inspector;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InspectionType type = InspectionType.IN_PROCESS;

    @Column(name = "scheduled_date", nullable = false)
    private LocalDate scheduledDate;

    @Column(name = "inspected_at")
    private Instant inspectedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InspectionStatus status = InspectionStatus.SCHEDULED;

    @Column(name = "sample_size", nullable = false)
    private int sampleSize = 1;

    @Column(name = "rejected_quantity", nullable = false, precision = 14, scale = 3)
    private BigDecimal rejectedQuantity = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "defect_category", length = 30)
    private DefectCategory defectCategory;

    @Column(length = 500)
    private String notes;
}
