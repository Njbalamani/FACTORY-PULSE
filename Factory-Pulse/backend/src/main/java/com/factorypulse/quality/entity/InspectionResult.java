package com.factorypulse.quality.entity;

import com.factorypulse.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "inspection_results",
        uniqueConstraints = @UniqueConstraint(name = "uk_inspection_result_parameter",
                columnNames = {"inspection_id", "parameter_id"}),
        indexes = @Index(name = "idx_iresult_inspection", columnList = "inspection_id"))
public class InspectionResult extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "inspection_id", nullable = false)
    private Inspection inspection;

    @ManyToOne(optional = false)
    @JoinColumn(name = "parameter_id", nullable = false)
    private QualityParameter parameter;

    @Column(name = "measured_value", nullable = false, precision = 12, scale = 4)
    private BigDecimal measuredValue;

    @Column(nullable = false)
    private boolean passed;

    @Column(length = 300)
    private String notes;
}
