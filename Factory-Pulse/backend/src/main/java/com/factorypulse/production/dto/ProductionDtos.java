package com.factorypulse.production.dto;

import com.factorypulse.common.enums.PlanStatus;
import com.factorypulse.common.enums.ScheduleStatus;
import com.factorypulse.production.entity.Product;
import com.factorypulse.production.entity.ProductionPlan;
import com.factorypulse.production.entity.ProductionSchedule;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class ProductionDtos {

    private ProductionDtos() {
    }

    public record ProductResponse(
            Long id, String code, String name, String category, String unit,
            BigDecimal standardCycleTimeSeconds, String description, boolean active
    ) {
        public static ProductResponse from(Product product) {
            return new ProductResponse(product.getId(), product.getCode(), product.getName(), product.getCategory(),
                    product.getUnit(), product.getStandardCycleTimeSeconds(), product.getDescription(),
                    product.isActive());
        }
    }

    public record ProductRequest(
            @NotBlank @Size(max = 30) String code,
            @NotBlank @Size(max = 150) String name,
            @NotBlank @Size(max = 80) String category,
            @NotBlank @Size(max = 20) String unit,
            @DecimalMin("0.0") BigDecimal standardCycleTimeSeconds,
            @Size(max = 500) String description,
            Boolean active
    ) {
    }

    public record PlanResponse(
            Long id,
            String planCode,
            String name,
            Long productId,
            String productName,
            Long lineId,
            String lineName,
            BigDecimal plannedQuantity,
            BigDecimal completedQuantity,
            BigDecimal dailyTarget,
            BigDecimal achievementPercentage,
            LocalDate startDate,
            LocalDate endDate,
            PlanStatus status,
            Long managerId,
            String managerName,
            String notes
    ) {
        public static PlanResponse from(ProductionPlan plan, BigDecimal completed) {
            BigDecimal achievement = plan.getPlannedQuantity().signum() == 0 ? BigDecimal.ZERO
                    : completed.multiply(BigDecimal.valueOf(100))
                    .divide(plan.getPlannedQuantity(), 2, java.math.RoundingMode.HALF_UP);
            return new PlanResponse(plan.getId(), plan.getPlanCode(), plan.getName(), plan.getProduct().getId(),
                    plan.getProduct().getName(), plan.getProductionLine().getId(), plan.getProductionLine().getName(),
                    plan.getPlannedQuantity(), completed, plan.getDailyTarget(), achievement,
                    plan.getStartDate(), plan.getEndDate(), plan.getStatus(),
                    plan.getManager() == null ? null : plan.getManager().getId(),
                    plan.getManager() == null ? null : plan.getManager().getFullName(), plan.getNotes());
        }
    }

    public record PlanRequest(
            @NotBlank @Size(max = 40) String planCode,
            @NotBlank @Size(max = 150) String name,
            @NotNull Long productId,
            @NotNull Long lineId,
            @NotNull @DecimalMin("0.001") BigDecimal plannedQuantity,
            @NotNull LocalDate startDate,
            @NotNull LocalDate endDate,
            @NotNull PlanStatus status,
            Long managerId,
            @Size(max = 500) String notes
    ) {
    }

    public record ScheduleResponse(
            Long id,
            Long planId,
            String planCode,
            LocalDate scheduleDate,
            Long shiftId,
            String shiftName,
            Long lineId,
            String lineName,
            BigDecimal plannedQuantity,
            BigDecimal completedQuantity,
            ScheduleStatus status,
            String notes
    ) {
        public static ScheduleResponse from(ProductionSchedule schedule) {
            return new ScheduleResponse(schedule.getId(), schedule.getProductionPlan().getId(),
                    schedule.getProductionPlan().getPlanCode(), schedule.getScheduleDate(), schedule.getShift().getId(),
                    schedule.getShift().getName(), schedule.getProductionLine().getId(),
                    schedule.getProductionLine().getName(), schedule.getPlannedQuantity(),
                    schedule.getCompletedQuantity(), schedule.getStatus(), schedule.getNotes());
        }
    }

    public record ScheduleRequest(
            @NotNull Long planId,
            @NotNull LocalDate scheduleDate,
            @NotNull Long shiftId,
            @NotNull Long lineId,
            @NotNull @DecimalMin("0.001") BigDecimal plannedQuantity,
            @NotNull ScheduleStatus status,
            @Size(max = 300) String notes
    ) {
    }

    public record CapacityResponse(
            Long lineId,
            String lineName,
            LocalDate date,
            BigDecimal capacityPerHour,
            long availableHours,
            BigDecimal theoreticalCapacity,
            BigDecimal committedQuantity,
            BigDecimal availableCapacity,
            boolean overCapacity
    ) {
    }
}
