package com.factorypulse.shifts.entity;

import com.factorypulse.common.entity.BaseEntity;
import com.factorypulse.common.enums.ShiftStatus;
import com.factorypulse.employees.entity.Employee;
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

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "shift_schedules",
        uniqueConstraints = @UniqueConstraint(name = "uk_shift_schedule_line_date_shift",
                columnNames = {"production_line_id", "schedule_date", "shift_id"}),
        indexes = {
                @Index(name = "idx_shiftsched_date", columnList = "schedule_date"),
                @Index(name = "idx_shiftsched_line", columnList = "production_line_id")
        })
public class ShiftSchedule extends BaseEntity {

    @Column(name = "schedule_date", nullable = false)
    private LocalDate scheduleDate;

    @ManyToOne(optional = false)
    @JoinColumn(name = "shift_id", nullable = false)
    private Shift shift;

    @ManyToOne(optional = false)
    @JoinColumn(name = "production_line_id", nullable = false)
    private ProductionLine productionLine;

    @ManyToOne
    @JoinColumn(name = "supervisor_id")
    private Employee supervisor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ShiftStatus status = ShiftStatus.PLANNED;

    @Column(length = 300)
    private String notes;
}
