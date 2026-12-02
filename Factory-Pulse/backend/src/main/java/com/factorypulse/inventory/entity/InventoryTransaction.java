package com.factorypulse.inventory.entity;

import com.factorypulse.common.entity.BaseEntity;
import com.factorypulse.common.enums.TransactionType;
import com.factorypulse.employees.entity.Employee;
import com.factorypulse.materials.entity.RawMaterial;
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

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "inventory_transactions",
        indexes = {
                @Index(name = "idx_invtx_material", columnList = "material_id"),
                @Index(name = "idx_invtx_created", columnList = "created_at"),
                @Index(name = "idx_invtx_type", columnList = "type"),
                @Index(name = "idx_invtx_reference", columnList = "reference_type,reference_id")
        })
public class InventoryTransaction extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "material_id", nullable = false)
    private RawMaterial material;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransactionType type;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal quantity;

    @Column(name = "quantity_before", nullable = false, precision = 14, scale = 3)
    private BigDecimal quantityBefore;

    @Column(name = "quantity_after", nullable = false, precision = 14, scale = 3)
    private BigDecimal quantityAfter;

    @Column(name = "reference_type", length = 40)
    private String referenceType;

    @Column(name = "reference_id", length = 60)
    private String referenceId;

    @Column(name = "performed_by", length = 100)
    private String performedBy;

    @Column(name = "transaction_time", nullable = false)
    private Instant transactionTime = Instant.now();

    @Column(length = 500)
    private String notes;

    @ManyToOne
    @JoinColumn(name = "employee_id")
    private Employee employee;
}
