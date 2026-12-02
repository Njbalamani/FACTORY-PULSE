package com.factorypulse.productionlines.dto;

import com.factorypulse.common.enums.LineStatus;
import com.factorypulse.common.enums.MachineStatus;
import com.factorypulse.common.enums.ProductionSource;
import com.factorypulse.common.enums.WorkOrderStatus;
import com.factorypulse.productionlines.entity.ProductionLine;
import com.factorypulse.productionlines.entity.ProductionLog;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class LineDtos {

    private LineDtos() {
    }

    public record LineResponse(
            Long id,
            String code,
            String name,
            String location,
            BigDecimal capacityPerHour,
            LineStatus status,
            Long supervisorId,
            String supervisorName,
            String description
    ) {
        public static LineResponse from(ProductionLine line) {
            return new LineResponse(line.getId(), line.getCode(), line.getName(), line.getLocation(),
                    line.getCapacityPerHour(), line.getStatus(),
                    line.getSupervisor() == null ? null : line.getSupervisor().getId(),
                    line.getSupervisor() == null ? null : line.getSupervisor().getFullName(),
                    line.getDescription());
        }
    }

    public record LineRequest(
            @NotBlank @Size(max = 30) String code,
            @NotBlank @Size(max = 120) String name,
            @Size(max = 120) String location,
            @NotNull @DecimalMin("0.001") BigDecimal capacityPerHour,
            @NotNull LineStatus status,
            Long supervisorId,
            @Size(max = 500) String description
    ) {
    }

    public record MachineStatusView(Long id, String code, String name, MachineStatus status) {
    }

    public record ActiveOrderView(Long id, String orderNumber, String productName, BigDecimal plannedQuantity,
                                  BigDecimal completedQuantity, BigDecimal completionPercentage,
                                  WorkOrderStatus status, String priority) {
    }

    public record LiveLineResponse(
            Long lineId,
            String lineCode,
            String lineName,
            LineStatus status,
            BigDecimal capacityPerHour,
            BigDecimal todayProduced,
            BigDecimal todayRejected,
            BigDecimal actualSpeedPerHour,
            String currentShift,
            List<MachineStatusView> machines,
            List<ActiveOrderView> activeWorkOrders,
            boolean simulated,
            Instant timestamp
    ) {
    }

    public record ProductionLogResponse(
            Long id,
            Long workOrderId,
            String orderNumber,
            Long lineId,
            String lineName,
            Long shiftId,
            String shiftName,
            LocalDate productionDate,
            BigDecimal quantityProduced,
            BigDecimal quantityRejected,
            ProductionSource source,
            BigDecimal productionSpeed,
            Instant recordedAt,
            String recordedBy
    ) {
        public static ProductionLogResponse from(ProductionLog log) {
            return new ProductionLogResponse(log.getId(), log.getWorkOrder().getId(),
                    log.getWorkOrder().getOrderNumber(), log.getProductionLine().getId(),
                    log.getProductionLine().getName(),
                    log.getShift() == null ? null : log.getShift().getId(),
                    log.getShift() == null ? null : log.getShift().getName(),
                    log.getProductionDate(), log.getQuantityProduced(), log.getQuantityRejected(),
                    log.getSource(), log.getProductionSpeed(), log.getRecordedAt(),
                    log.getRecordedBy() == null ? null : log.getRecordedBy().getFullName());
        }
    }

    public record TelemetryMessage(
            String type,
            Long lineId,
            String lineCode,
            BigDecimal produced,
            BigDecimal rejected,
            BigDecimal speed,
            boolean simulated,
            Instant timestamp,
            Object payload
    ) {
    }
}
