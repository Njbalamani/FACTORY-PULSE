package com.factorypulse.machines.dto;

import com.factorypulse.common.enums.DowntimeCategory;
import com.factorypulse.common.enums.MachineStatus;
import com.factorypulse.machines.entity.Machine;
import com.factorypulse.machines.entity.MachineDowntime;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public final class MachineDtos {

    private MachineDtos() {
    }

    public record MachineResponse(
            Long id,
            String code,
            String name,
            String type,
            String manufacturer,
            String model,
            String serialNumber,
            Long lineId,
            String lineName,
            BigDecimal capacityPerHour,
            MachineStatus status,
            BigDecimal availabilityTarget,
            LocalDate commissionedDate,
            LocalDate lastMaintenanceDate,
            LocalDate nextMaintenanceDate,
            String notes
    ) {
        public static MachineResponse from(Machine machine) {
            return new MachineResponse(machine.getId(), machine.getCode(), machine.getName(), machine.getType(),
                    machine.getManufacturer(), machine.getModel(), machine.getSerialNumber(),
                    machine.getProductionLine() == null ? null : machine.getProductionLine().getId(),
                    machine.getProductionLine() == null ? null : machine.getProductionLine().getName(),
                    machine.getCapacityPerHour(), machine.getStatus(), machine.getAvailabilityTarget(),
                    machine.getCommissionedDate(), machine.getLastMaintenanceDate(), machine.getNextMaintenanceDate(),
                    machine.getNotes());
        }
    }

    public record MachineRequest(
            @NotBlank @Size(max = 30) String code,
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Size(max = 80) String type,
            @Size(max = 100) String manufacturer,
            @Size(max = 100) String model,
            @NotBlank @Size(max = 80) String serialNumber,
            Long lineId,
            @DecimalMin("0.0") BigDecimal capacityPerHour,
            @NotNull MachineStatus status,
            @DecimalMin("0.0") BigDecimal availabilityTarget,
            LocalDate commissionedDate,
            LocalDate lastMaintenanceDate,
            LocalDate nextMaintenanceDate,
            @Size(max = 500) String notes
    ) {
    }

    public record DowntimeResponse(
            Long id,
            Long machineId,
            String machineName,
            String reason,
            DowntimeCategory category,
            Instant startTime,
            Instant endTime,
            Long durationMinutes,
            String reportedBy,
            String notes
    ) {
        public static DowntimeResponse from(MachineDowntime downtime) {
            return new DowntimeResponse(downtime.getId(), downtime.getMachine().getId(),
                    downtime.getMachine().getName(), downtime.getReason(), downtime.getCategory(),
                    downtime.getStartTime(), downtime.getEndTime(), downtime.getDurationMinutes(),
                    downtime.getReportedBy() == null ? null : downtime.getReportedBy().getFullName(),
                    downtime.getNotes());
        }
    }

    public record DowntimeRequest(
            @NotBlank @Size(max = 300) String reason,
            @NotNull DowntimeCategory category,
            Instant startTime,
            Long reportedByEmployeeId,
            @Size(max = 500) String notes
    ) {
    }

    public record MachineStatusRequest(@NotNull MachineStatus status) {
    }
}
