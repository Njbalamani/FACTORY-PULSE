package com.factorypulse.machines.entity;

import com.factorypulse.common.entity.BaseEntity;
import com.factorypulse.common.enums.MachineStatus;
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
@Table(name = "machines",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_machines_code", columnNames = "code"),
                @UniqueConstraint(name = "uk_machines_serial", columnNames = "serial_number")
        },
        indexes = {
                @Index(name = "idx_machines_code", columnList = "code"),
                @Index(name = "idx_machines_line", columnList = "production_line_id"),
                @Index(name = "idx_machines_status", columnList = "status")
        })
public class Machine extends BaseEntity {

    @Column(nullable = false, length = 30)
    private String code;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 80)
    private String type;

    @Column(length = 100)
    private String manufacturer;

    @Column(length = 100)
    private String model;

    @Column(name = "serial_number", nullable = false, length = 80)
    private String serialNumber;

    @ManyToOne
    @JoinColumn(name = "production_line_id")
    private ProductionLine productionLine;

    @Column(name = "capacity_per_hour", precision = 12, scale = 2)
    private BigDecimal capacityPerHour;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private MachineStatus status = MachineStatus.AVAILABLE;

    @Column(name = "availability_target", precision = 5, scale = 2)
    private BigDecimal availabilityTarget = BigDecimal.valueOf(95);

    @Column(name = "commissioned_date")
    private LocalDate commissionedDate;

    @Column(name = "last_maintenance_date")
    private LocalDate lastMaintenanceDate;

    @Column(name = "next_maintenance_date")
    private LocalDate nextMaintenanceDate;

    @Column(length = 500)
    private String notes;
}
