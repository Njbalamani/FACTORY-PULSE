package com.factorypulse.productionlines.entity;

import com.factorypulse.common.entity.BaseEntity;
import com.factorypulse.common.enums.LineStatus;
import com.factorypulse.employees.entity.Employee;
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

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "production_lines",
        uniqueConstraints = @UniqueConstraint(name = "uk_lines_code", columnNames = "code"),
        indexes = {
                @Index(name = "idx_lines_code", columnList = "code"),
                @Index(name = "idx_lines_status", columnList = "status")
        })
public class ProductionLine extends BaseEntity {

    @Column(nullable = false, length = 30)
    private String code;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 120)
    private String location;

    @Column(name = "capacity_per_hour", nullable = false, precision = 12, scale = 2)
    private BigDecimal capacityPerHour;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LineStatus status = LineStatus.IDLE;

    @ManyToOne
    @JoinColumn(name = "supervisor_id")
    private Employee supervisor;

    @Column(length = 500)
    private String description;
}
