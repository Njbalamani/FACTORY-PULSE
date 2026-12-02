package com.factorypulse.machines.entity;

import com.factorypulse.common.entity.BaseEntity;
import com.factorypulse.common.enums.DowntimeCategory;
import com.factorypulse.employees.entity.Employee;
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

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "machine_downtimes",
        indexes = {
                @Index(name = "idx_downtime_machine", columnList = "machine_id"),
                @Index(name = "idx_downtime_start", columnList = "start_time"),
                @Index(name = "idx_downtime_end", columnList = "end_time")
        })
public class MachineDowntime extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "machine_id", nullable = false)
    private Machine machine;

    @Column(nullable = false, length = 300)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DowntimeCategory category;

    @Column(name = "start_time", nullable = false)
    private Instant startTime;

    @Column(name = "end_time")
    private Instant endTime;

    @Column(name = "duration_minutes")
    private Long durationMinutes;

    @ManyToOne
    @JoinColumn(name = "reported_by_id")
    private Employee reportedBy;

    @Column(length = 500)
    private String notes;

    public boolean isOpen() {
        return endTime == null;
    }
}
