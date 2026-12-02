package com.factorypulse.analytics.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class AnalyticsDtos {

    private AnalyticsDtos() {
    }

    public record TrendPoint(LocalDate date, BigDecimal produced, BigDecimal rejected, BigDecimal planned) {
    }

    public record LineKpi(Long lineId, String lineName, BigDecimal produced, BigDecimal rejected,
                          BigDecimal defectRatePercentage) {
    }

    public record ShiftKpi(String shiftCode, String shiftName, BigDecimal produced, BigDecimal rejected,
                           BigDecimal defectRatePercentage) {
    }

    public record DowntimeKpi(Long machineId, String machineName, long downtimeMinutes) {
    }

    public record DefectKpi(String category, long occurrences, BigDecimal rejectedQuantity) {
    }

    public record DashboardResponse(
            LocalDate from,
            LocalDate to,
            Instant generatedAt,
            BigDecimal totalProduced,
            BigDecimal totalRejected,
            BigDecimal totalPlanned,
            BigDecimal targetAchievementPercentage,
            BigDecimal defectRatePercentage,
            BigDecimal rejectionPercentage,
            BigDecimal machineUtilizationPercentage,
            BigDecimal downtimePercentage,
            long totalDowntimeMinutes,
            long activeWorkOrders,
            long inProgressWorkOrders,
            long activeLines,
            long totalMachines,
            long machinesDown,
            long openMaintenanceOrders,
            long lowStockItems,
            long pendingInspections,
            long openCorrectiveActions,
            List<TrendPoint> productionTrend,
            List<LineKpi> linePerformance,
            List<ShiftKpi> shiftPerformance,
            List<DowntimeKpi> topDowntimeMachines,
            List<DefectKpi> defectBreakdown,
            boolean telemetrySimulated
    ) {
    }

    public record QualityReport(
            LocalDate from,
            LocalDate to,
            long totalInspections,
            long passed,
            long failed,
            long scheduled,
            BigDecimal passRatePercentage,
            BigDecimal rejectedQuantity,
            BigDecimal defectRatePercentage,
            List<DefectKpi> defects
    ) {
    }

    public record MachineUtilizationRow(
            Long machineId,
            String machineCode,
            String machineName,
            String lineName,
            String status,
            long downtimeMinutes,
            BigDecimal utilizationPercentage
    ) {
    }

    public record ShiftPerformanceRow(
            String shiftCode,
            String shiftName,
            BigDecimal produced,
            BigDecimal rejected,
            BigDecimal rejectionPercentage,
            long attendancePresent,
            long attendanceTotal
    ) {
    }

    public record InventoryConsumptionRow(
            Long materialId,
            String materialCode,
            String materialName,
            String unit,
            BigDecimal consumedQuantity
    ) {
    }

    public record MonthlyReport(
            int year,
            int month,
            LocalDate periodStart,
            LocalDate periodEnd,
            BigDecimal totalProduced,
            BigDecimal totalRejected,
            BigDecimal totalPlanned,
            BigDecimal targetAchievementPercentage,
            BigDecimal rejectionPercentage,
            BigDecimal defectRatePercentage,
            BigDecimal downtimePercentage,
            BigDecimal machineUtilizationPercentage,
            long completedWorkOrders,
            long qualityInspections,
            long qualityFailures,
            List<TrendPoint> dailyTrend,
            List<LineKpi> linePerformance,
            List<ShiftKpi> shiftPerformance,
            List<DowntimeKpi> downtimeByMachine,
            List<InventoryConsumptionRow> materialConsumption
    ) {
    }
}
