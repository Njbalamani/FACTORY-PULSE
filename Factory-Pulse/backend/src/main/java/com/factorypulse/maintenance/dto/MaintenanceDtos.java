package com.factorypulse.maintenance.dto;

import com.factorypulse.common.enums.MaintenanceStatus;
import com.factorypulse.common.enums.MaintenanceType;
import com.factorypulse.common.enums.Priority;
import com.factorypulse.maintenance.entity.MaintenanceOrder;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public final class MaintenanceDtos {

    private MaintenanceDtos() {
    }

    public record MaintenanceResponse(
            Long id,
            String orderNumber,
            Long machineId,
            String machineName,
            MaintenanceType type,
            Priority priority,
            MaintenanceStatus status,
            Long assignedToId,
            String assignedToName,
            String description,
            LocalDate scheduledDate,
            Instant startedAt,
            Instant completedAt,
            Long downtimeMinutes,
            BigDecimal cost,
            String resolution,
            String notes
    ) {
        public static MaintenanceResponse from(MaintenanceOrder order) {
            return new MaintenanceResponse(order.getId(), order.getOrderNumber(), order.getMachine().getId(),
                    order.getMachine().getName(), order.getType(), order.getPriority(), order.getStatus(),
                    order.getAssignedTo() == null ? null : order.getAssignedTo().getId(),
                    order.getAssignedTo() == null ? null : order.getAssignedTo().getFullName(),
                    order.getDescription(), order.getScheduledDate(), order.getStartedAt(), order.getCompletedAt(),
                    order.getDowntimeMinutes(), order.getCost(), order.getResolution(), order.getNotes());
        }
    }

    public record MaintenanceRequest(
            @NotNull Long machineId,
            @NotNull MaintenanceType type,
            @NotNull Priority priority,
            Long assignedToId,
            @NotBlank @Size(max = 500) String description,
            @NotNull LocalDate scheduledDate,
            @Size(max = 500) String notes
    ) {
    }

    public record BreakdownRequest(
            @NotNull Long machineId,
            @NotBlank @Size(max = 500) String description,
            @NotNull Priority priority,
            Long assignedToId,
            @Size(max = 500) String notes
    ) {
    }

    public record CompleteRequest(
            @NotBlank @Size(max = 1000) String resolution,
            @DecimalMin("0.0") BigDecimal cost,
            Long downtimeMinutes
    ) {
    }

    public record MaintenanceSummary(
            long scheduled,
            long inProgress,
            long completed,
            long overdue,
            long breakdowns
    ) {
    }
}
