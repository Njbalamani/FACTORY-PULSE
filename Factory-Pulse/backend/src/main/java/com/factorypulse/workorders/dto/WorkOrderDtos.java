package com.factorypulse.workorders.dto;

import com.factorypulse.common.enums.Priority;
import com.factorypulse.common.enums.WorkOrderStatus;
import com.factorypulse.workorders.entity.WorkOrder;
import com.factorypulse.workorders.entity.WorkOrderMaterial;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class WorkOrderDtos {

    private WorkOrderDtos() {
    }

    public record MaterialResponse(
            Long id,
            Long materialId,
            String materialCode,
            String materialName,
            String unit,
            BigDecimal requiredQuantity,
            BigDecimal allocatedQuantity,
            BigDecimal consumedQuantity,
            BigDecimal remainingRequired
    ) {
        public static MaterialResponse from(WorkOrderMaterial material) {
            return new MaterialResponse(material.getId(), material.getMaterial().getId(),
                    material.getMaterial().getCode(), material.getMaterial().getName(),
                    material.getMaterial().getUnit(), material.getRequiredQuantity(),
                    material.getAllocatedQuantity(), material.getConsumedQuantity(), material.getRemainingRequired());
        }
    }

    public record MaterialRequest(
            @NotNull Long materialId,
            @NotNull @DecimalMin("0.001") BigDecimal requiredQuantity,
            @DecimalMin("0.0") BigDecimal allocatedQuantity
    ) {
    }

    public record WorkOrderResponse(
            Long id,
            String orderNumber,
            Long productId,
            String productName,
            Long lineId,
            String lineName,
            Long planId,
            String planCode,
            BigDecimal plannedQuantity,
            BigDecimal completedQuantity,
            BigDecimal rejectedQuantity,
            BigDecimal remainingQuantity,
            BigDecimal completionPercentage,
            Priority priority,
            WorkOrderStatus status,
            LocalDate plannedStart,
            LocalDate plannedEnd,
            Instant actualStart,
            Instant actualEnd,
            Long supervisorId,
            String supervisorName,
            Long operatorId,
            String operatorName,
            String notes,
            List<MaterialResponse> materials
    ) {
        public static WorkOrderResponse from(WorkOrder order, List<WorkOrderMaterial> materials) {
            return new WorkOrderResponse(order.getId(), order.getOrderNumber(), order.getProduct().getId(),
                    order.getProduct().getName(), order.getProductionLine().getId(),
                    order.getProductionLine().getName(),
                    order.getProductionPlan() == null ? null : order.getProductionPlan().getId(),
                    order.getProductionPlan() == null ? null : order.getProductionPlan().getPlanCode(),
                    order.getPlannedQuantity(), order.getCompletedQuantity(), order.getRejectedQuantity(),
                    order.getRemainingQuantity(), order.getCompletionPercentage(), order.getPriority(), order.getStatus(),
                    order.getPlannedStart(), order.getPlannedEnd(), order.getActualStart(), order.getActualEnd(),
                    order.getSupervisor() == null ? null : order.getSupervisor().getId(),
                    order.getSupervisor() == null ? null : order.getSupervisor().getFullName(),
                    order.getOperator() == null ? null : order.getOperator().getId(),
                    order.getOperator() == null ? null : order.getOperator().getFullName(),
                    order.getNotes(), materials.stream().map(MaterialResponse::from).toList());
        }
    }

    public record CreateRequest(
            @Size(max = 40) String orderNumber,
            @NotNull Long productId,
            @NotNull Long lineId,
            Long planId,
            @NotNull @DecimalMin("0.001") BigDecimal plannedQuantity,
            @NotNull Priority priority,
            @NotNull LocalDate plannedStart,
            @NotNull LocalDate plannedEnd,
            Long supervisorId,
            Long operatorId,
            @Size(max = 500) String notes,
            @Valid List<MaterialRequest> materials
    ) {
    }

    public record UpdateRequest(
            @NotNull Long productId,
            @NotNull Long lineId,
            Long planId,
            @NotNull @DecimalMin("0.001") BigDecimal plannedQuantity,
            @NotNull Priority priority,
            @NotNull LocalDate plannedStart,
            @NotNull LocalDate plannedEnd,
            Long supervisorId,
            Long operatorId,
            @Size(max = 500) String notes
    ) {
    }

    public record ProductionRecordRequest(
            @NotNull @DecimalMin("0.0") BigDecimal quantityProduced,
            @DecimalMin("0.0") BigDecimal quantityRejected,
            Long shiftId,
            Long machineId,
            Long recordedByEmployeeId,
            @Size(max = 300) String notes
    ) {
    }

    public record ConsumeMaterialRequest(
            @NotNull Long materialId,
            @NotNull @DecimalMin("0.001") BigDecimal quantity,
            @Size(max = 500) String notes
    ) {
    }

    public record StatusChangeRequest(@Size(max = 300) String notes) {
    }

    public record ProgressResponse(
            Long workOrderId,
            String orderNumber,
            BigDecimal plannedQuantity,
            BigDecimal completedQuantity,
            BigDecimal rejectedQuantity,
            BigDecimal completionPercentage,
            WorkOrderStatus status,
            List<MaterialResponse> materials
    ) {
    }

    public record AllocationRequest(
            @NotNull Long materialId,
            @NotNull @DecimalMin("0.001") BigDecimal requiredQuantity,
            @NotNull @DecimalMin("0.0") BigDecimal allocatedQuantity
    ) {
    }
}
