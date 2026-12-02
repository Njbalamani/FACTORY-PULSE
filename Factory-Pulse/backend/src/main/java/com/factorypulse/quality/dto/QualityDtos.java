package com.factorypulse.quality.dto;

import com.factorypulse.common.enums.CorrectiveActionStatus;
import com.factorypulse.common.enums.DefectCategory;
import com.factorypulse.common.enums.InspectionStatus;
import com.factorypulse.common.enums.InspectionType;
import com.factorypulse.quality.entity.CorrectiveAction;
import com.factorypulse.quality.entity.Inspection;
import com.factorypulse.quality.entity.InspectionResult;
import com.factorypulse.quality.entity.QualityParameter;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class QualityDtos {

    private QualityDtos() {
    }

    public record ParameterResponse(
            Long id, Long productId, String productName, String name, String unit,
            BigDecimal minValue, BigDecimal maxValue, BigDecimal targetValue, String method, boolean active
    ) {
        public static ParameterResponse from(QualityParameter parameter) {
            return new ParameterResponse(parameter.getId(), parameter.getProduct().getId(),
                    parameter.getProduct().getName(), parameter.getName(), parameter.getUnit(),
                    parameter.getMinValue(), parameter.getMaxValue(), parameter.getTargetValue(),
                    parameter.getMethod(), parameter.isActive());
        }
    }

    public record ParameterRequest(
            @NotNull Long productId,
            @NotBlank @Size(max = 120) String name,
            @Size(max = 20) String unit,
            BigDecimal minValue,
            BigDecimal maxValue,
            BigDecimal targetValue,
            @Size(max = 120) String method,
            Boolean active
    ) {
    }

    public record ResultResponse(
            Long id, Long parameterId, String parameterName, String unit,
            BigDecimal measuredValue, BigDecimal minValue, BigDecimal maxValue, boolean passed, String notes
    ) {
        public static ResultResponse from(InspectionResult result) {
            return new ResultResponse(result.getId(), result.getParameter().getId(),
                    result.getParameter().getName(), result.getParameter().getUnit(), result.getMeasuredValue(),
                    result.getParameter().getMinValue(), result.getParameter().getMaxValue(), result.isPassed(),
                    result.getNotes());
        }
    }

    public record InspectionResponse(
            Long id,
            String inspectionNumber,
            Long workOrderId,
            String orderNumber,
            Long productId,
            String productName,
            Long inspectorId,
            String inspectorName,
            InspectionType type,
            LocalDate scheduledDate,
            Instant inspectedAt,
            InspectionStatus status,
            int sampleSize,
            BigDecimal rejectedQuantity,
            DefectCategory defectCategory,
            String notes,
            List<ResultResponse> results
    ) {
        public static InspectionResponse from(Inspection inspection, List<InspectionResult> results) {
            return new InspectionResponse(inspection.getId(), inspection.getInspectionNumber(),
                    inspection.getWorkOrder() == null ? null : inspection.getWorkOrder().getId(),
                    inspection.getWorkOrder() == null ? null : inspection.getWorkOrder().getOrderNumber(),
                    inspection.getProduct().getId(), inspection.getProduct().getName(),
                    inspection.getInspector() == null ? null : inspection.getInspector().getId(),
                    inspection.getInspector() == null ? null : inspection.getInspector().getFullName(),
                    inspection.getType(), inspection.getScheduledDate(), inspection.getInspectedAt(),
                    inspection.getStatus(), inspection.getSampleSize(), inspection.getRejectedQuantity(),
                    inspection.getDefectCategory(), inspection.getNotes(),
                    results.stream().map(ResultResponse::from).toList());
        }
    }

    public record InspectionRequest(
            Long workOrderId,
            Long productId,
            Long inspectorId,
            @NotNull InspectionType type,
            @NotNull LocalDate scheduledDate,
            @Positive int sampleSize,
            @Size(max = 500) String notes
    ) {
    }

    public record RecordResultRequest(
            @NotNull Long parameterId,
            @NotNull BigDecimal measuredValue,
            @Size(max = 300) String notes
    ) {
    }

    public record CompleteInspectionRequest(
            @DecimalMin("0.0") BigDecimal rejectedQuantity,
            DefectCategory defectCategory,
            @Size(max = 500) String notes
    ) {
    }

    public record CorrectiveActionResponse(
            Long id,
            Long inspectionId,
            String inspectionNumber,
            String description,
            String rootCause,
            String actionTaken,
            Long assignedToId,
            String assignedToName,
            LocalDate dueDate,
            Instant completedAt,
            CorrectiveActionStatus status
    ) {
        public static CorrectiveActionResponse from(CorrectiveAction action) {
            return new CorrectiveActionResponse(action.getId(), action.getInspection().getId(),
                    action.getInspection().getInspectionNumber(), action.getDescription(), action.getRootCause(),
                    action.getActionTaken(),
                    action.getAssignedTo() == null ? null : action.getAssignedTo().getId(),
                    action.getAssignedTo() == null ? null : action.getAssignedTo().getFullName(),
                    action.getDueDate(), action.getCompletedAt(), action.getStatus());
        }
    }

    public record CorrectiveActionRequest(
            @NotNull Long inspectionId,
            @NotBlank @Size(max = 500) String description,
            @Size(max = 500) String rootCause,
            Long assignedToId,
            @NotNull LocalDate dueDate
    ) {
    }

    public record CorrectiveActionUpdateRequest(
            @Size(max = 500) String rootCause,
            @Size(max = 1000) String actionTaken,
            Long assignedToId,
            LocalDate dueDate,
            CorrectiveActionStatus status
    ) {
    }
}
