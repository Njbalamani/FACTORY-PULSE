package com.factorypulse.quality.entity;

import com.factorypulse.common.entity.BaseEntity;
import com.factorypulse.common.enums.CorrectiveActionStatus;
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
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "corrective_actions",
        indexes = {
                @Index(name = "idx_ca_inspection", columnList = "inspection_id"),
                @Index(name = "idx_ca_status", columnList = "status"),
                @Index(name = "idx_ca_due", columnList = "due_date")
        })
public class CorrectiveAction extends BaseEntity {

    @ManyToOne(optional = false)
    @JoinColumn(name = "inspection_id", nullable = false)
    private Inspection inspection;

    @Column(nullable = false, length = 500)
    private String description;

    @Column(name = "root_cause", length = 500)
    private String rootCause;

    @Column(name = "action_taken", length = 1000)
    private String actionTaken;

    @ManyToOne
    @JoinColumn(name = "assigned_to_id")
    private Employee assignedTo;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CorrectiveActionStatus status = CorrectiveActionStatus.OPEN;
}
