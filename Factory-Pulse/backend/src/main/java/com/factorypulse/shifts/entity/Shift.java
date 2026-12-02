package com.factorypulse.shifts.entity;

import com.factorypulse.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "shifts",
        uniqueConstraints = @UniqueConstraint(name = "uk_shifts_code", columnNames = "code"),
        indexes = @Index(name = "idx_shifts_code", columnList = "code"))
public class Shift extends BaseEntity {

    @Column(nullable = false, length = 20)
    private String code;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(length = 255)
    private String description;

    @Column(nullable = false)
    private boolean active = true;
}
