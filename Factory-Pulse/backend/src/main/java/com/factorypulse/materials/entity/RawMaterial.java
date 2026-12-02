package com.factorypulse.materials.entity;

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
@Table(name = "raw_materials",
        uniqueConstraints = @UniqueConstraint(name = "uk_materials_code", columnNames = "code"),
        indexes = {
                @Index(name = "idx_materials_code", columnList = "code"),
                @Index(name = "idx_materials_supplier", columnList = "supplier_id"),
                @Index(name = "idx_materials_name", columnList = "name")
        })
public class RawMaterial extends BaseEntity {

    @Column(nullable = false, length = 30)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 80)
    private String category;

    @Column(nullable = false, length = 20)
    private String unit;

    @Column(name = "quantity_on_hand", nullable = false, precision = 14, scale = 3)
    private BigDecimal quantityOnHand = BigDecimal.ZERO;

    @Column(name = "reorder_level", nullable = false, precision = 14, scale = 3)
    private BigDecimal reorderLevel = BigDecimal.ZERO;

    @Column(name = "unit_cost", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitCost = BigDecimal.ZERO;

    @ManyToOne
    @JoinColumn(name = "supplier_id")
    private Supplier supplier;

    @Column(length = 120)
    private String storageLocation;

    @Column(nullable = false)
    private boolean active = true;

    public boolean isLowStock() {
        return quantityOnHand.compareTo(reorderLevel) <= 0;
    }
}
