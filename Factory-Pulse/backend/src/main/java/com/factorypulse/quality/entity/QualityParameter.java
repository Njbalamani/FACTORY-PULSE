package com.factorypulse.quality.entity;

import com.factorypulse.common.entity.BaseEntity;
import com.factorypulse.production.entity.Product;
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
@Table(name = "quality_parameters",
        uniqueConstraints = @UniqueConstraint(name = "uk_quality_parameter_product_name",
                columnNames = {"product_id", "name"}),
        indexes = @Index(name = "idx_qparam_product", columnList = "product_id"))
public class QualityParameter extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 20)
    private String unit;

    @Column(name = "min_value", precision = 12, scale = 4)
    private BigDecimal minValue;

    @Column(name = "max_value", precision = 12, scale = 4)
    private BigDecimal maxValue;

    @Column(name = "target_value", precision = 12, scale = 4)
    private BigDecimal targetValue;

    @Column(length = 120)
    private String method;

    @Column(nullable = false)
    private boolean active = true;

    public boolean isWithinTolerance(BigDecimal value) {
        if (value == null) {
            return false;
        }
        if (minValue != null && value.compareTo(minValue) < 0) {
            return false;
        }
        return maxValue == null || value.compareTo(maxValue) <= 0;
    }
}
