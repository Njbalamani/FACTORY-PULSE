package com.factorypulse.workorders.entity;

import com.factorypulse.common.entity.BaseEntity;
import com.factorypulse.materials.entity.RawMaterial;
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
@Table(name = "work_order_materials",
        uniqueConstraints = @UniqueConstraint(name = "uk_work_order_material", columnNames = {"work_order_id", "material_id"}),
        indexes = {
                @Index(name = "idx_wom_order", columnList = "work_order_id"),
                @Index(name = "idx_wom_material", columnList = "material_id")
        })
public class WorkOrderMaterial extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "work_order_id", nullable = false)
    private WorkOrder workOrder;

    @ManyToOne(optional = false)
    @JoinColumn(name = "material_id", nullable = false)
    private RawMaterial material;

    @Column(name = "required_quantity", nullable = false, precision = 14, scale = 3)
    private BigDecimal requiredQuantity;

    @Column(name = "allocated_quantity", nullable = false, precision = 14, scale = 3)
    private BigDecimal allocatedQuantity = BigDecimal.ZERO;

    @Column(name = "consumed_quantity", nullable = false, precision = 14, scale = 3)
    private BigDecimal consumedQuantity = BigDecimal.ZERO;

    public BigDecimal getRemainingRequired() {
        BigDecimal remaining = requiredQuantity.subtract(consumedQuantity);
        return remaining.signum() < 0 ? BigDecimal.ZERO : remaining;
    }
}
