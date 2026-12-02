package com.factorypulse.analytics.service;

import com.factorypulse.analytics.dto.AnalyticsDtos;
import com.factorypulse.common.enums.AttendanceStatus;
import com.factorypulse.common.enums.CorrectiveActionStatus;
import com.factorypulse.common.enums.InspectionStatus;
import com.factorypulse.common.enums.LineStatus;
import com.factorypulse.common.enums.MachineStatus;
import com.factorypulse.common.enums.MaintenanceStatus;
import com.factorypulse.common.enums.ProductionSource;
import com.factorypulse.common.enums.WorkOrderStatus;
import com.factorypulse.common.exception.BusinessException;
import com.factorypulse.inventory.repository.InventoryTransactionRepository;
import com.factorypulse.machines.entity.Machine;
import com.factorypulse.machines.repository.MachineDowntimeRepository;
import com.factorypulse.machines.repository.MachineRepository;
import com.factorypulse.maintenance.repository.MaintenanceOrderRepository;
import com.factorypulse.materials.repository.RawMaterialRepository;
import com.factorypulse.production.repository.ProductionScheduleRepository;
import com.factorypulse.productionlines.repository.ProductionLineRepository;
import com.factorypulse.productionlines.repository.ProductionLogRepository;
import com.factorypulse.quality.repository.CorrectiveActionRepository;
import com.factorypulse.quality.repository.InspectionRepository;
import com.factorypulse.shifts.entity.Attendance;
import com.factorypulse.shifts.repository.AttendanceRepository;
import com.factorypulse.workorders.repository.WorkOrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class AnalyticsServiceImpl implements AnalyticsService {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final List<WorkOrderStatus> ACTIVE_WORK_ORDERS = List.of(WorkOrderStatus.DRAFT,
            WorkOrderStatus.RELEASED, WorkOrderStatus.IN_PROGRESS, WorkOrderStatus.ON_HOLD);
    private static final List<MaintenanceStatus> OPEN_MAINTENANCE = List.of(MaintenanceStatus.SCHEDULED,
            MaintenanceStatus.IN_PROGRESS, MaintenanceStatus.OVERDUE);

    private final ProductionLogRepository productionLogRepository;
    private final ProductionScheduleRepository scheduleRepository;
    private final WorkOrderRepository workOrderRepository;
    private final MachineRepository machineRepository;
    private final MachineDowntimeRepository downtimeRepository;
    private final ProductionLineRepository lineRepository;
    private final MaintenanceOrderRepository maintenanceRepository;
    private final RawMaterialRepository rawMaterialRepository;
    private final InspectionRepository inspectionRepository;
    private final CorrectiveActionRepository correctiveActionRepository;
    private final InventoryTransactionRepository inventoryTransactionRepository;
    private final AttendanceRepository attendanceRepository;

    public AnalyticsServiceImpl(ProductionLogRepository productionLogRepository,
                                ProductionScheduleRepository scheduleRepository,
                                WorkOrderRepository workOrderRepository,
                                MachineRepository machineRepository,
                                MachineDowntimeRepository downtimeRepository,
                                ProductionLineRepository lineRepository,
                                MaintenanceOrderRepository maintenanceRepository,
                                RawMaterialRepository rawMaterialRepository,
                                InspectionRepository inspectionRepository,
                                CorrectiveActionRepository correctiveActionRepository,
                                InventoryTransactionRepository inventoryTransactionRepository,
                                AttendanceRepository attendanceRepository) {
        this.productionLogRepository = productionLogRepository;
        this.scheduleRepository = scheduleRepository;
        this.workOrderRepository = workOrderRepository;
        this.machineRepository = machineRepository;
        this.downtimeRepository = downtimeRepository;
        this.lineRepository = lineRepository;
        this.maintenanceRepository = maintenanceRepository;
        this.rawMaterialRepository = rawMaterialRepository;
        this.inspectionRepository = inspectionRepository;
        this.correctiveActionRepository = correctiveActionRepository;
        this.inventoryTransactionRepository = inventoryTransactionRepository;
        this.attendanceRepository = attendanceRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public AnalyticsDtos.DashboardResponse dashboard(LocalDate from, LocalDate to) {
        DateRange range = validateRange(from, to);
        Instant start = startOf(range.from());
        Instant end = endOf(range.to());

        BigDecimal produced = nz(productionLogRepository.sumProducedBetween(range.from(), range.to()));
        BigDecimal rejected = nz(productionLogRepository.sumRejectedBetween(range.from(), range.to()));
        BigDecimal planned = nz(scheduleRepository.sumPlannedBetween(range.from(), range.to()));
        long downtimeMinutes = nzLong(downtimeRepository.sumDowntimeMinutes(start, end));
        long totalMachines = machineRepository.count();
        BigDecimal periodMinutes = BigDecimal.valueOf(totalMachines)
                .multiply(BigDecimal.valueOf(minutesBetween(start, end)));
        BigDecimal downtimePercentage = percent(BigDecimal.valueOf(downtimeMinutes), periodMinutes);
        BigDecimal utilization = clamp(HUNDRED.subtract(downtimePercentage));

        List<AnalyticsDtos.TrendPoint> trend = dailyTrend(range.from(), range.to());
        List<AnalyticsDtos.LineKpi> lines = linePerformance(range.from(), range.to());
        List<AnalyticsDtos.ShiftKpi> shifts = shiftPerformanceKpi(range.from(), range.to());
        List<AnalyticsDtos.DowntimeKpi> downtime = downtimeByMachine(start, end);
        List<AnalyticsDtos.DefectKpi> defects = defects(range.from(), range.to());

        long activeWorkOrders = workOrderRepository.countByStatusIn(ACTIVE_WORK_ORDERS);
        long inProgressWorkOrders = workOrderRepository.countByStatus(WorkOrderStatus.IN_PROGRESS);
        long activeLines = lineRepository.findByStatus(LineStatus.ACTIVE).size();
        long machinesDown = machineRepository.countByStatus(MachineStatus.BREAKDOWN)
                + machineRepository.countByStatus(MachineStatus.UNDER_MAINTENANCE);
        long openMaintenance = maintenanceRepository.countByStatusIn(OPEN_MAINTENANCE);
        long lowStock = rawMaterialRepository.countLowStock();
        long pendingInspections = inspectionRepository.countByStatus(InspectionStatus.SCHEDULED)
                + inspectionRepository.countByStatus(InspectionStatus.IN_PROGRESS);
        long openCorrectiveActions = correctiveActionRepository.countByStatus(CorrectiveActionStatus.OPEN)
                + correctiveActionRepository.countByStatus(CorrectiveActionStatus.IN_PROGRESS);
        boolean telemetrySimulated = productionLogRepository.countBySource(ProductionSource.SIMULATED) > 0;

        return new AnalyticsDtos.DashboardResponse(range.from(), range.to(), Instant.now(), produced, rejected,
                planned, percent(produced, planned), defectRate(produced, rejected), percent(rejected, produced),
                utilization, downtimePercentage, downtimeMinutes, activeWorkOrders, inProgressWorkOrders,
                activeLines, totalMachines, machinesDown, openMaintenance, lowStock, pendingInspections,
                openCorrectiveActions, trend, lines, shifts, downtime, defects, telemetrySimulated);
    }

    @Override
    @Transactional(readOnly = true)
    public AnalyticsDtos.QualityReport qualityReport(LocalDate from, LocalDate to) {
        DateRange range = validateRange(from, to);
        Map<InspectionStatus, Long> counts = inspectionStatusCounts(range.from(), range.to());
        long total = counts.values().stream().mapToLong(Long::longValue).sum();
        long passed = counts.getOrDefault(InspectionStatus.PASSED, 0L);
        long failed = counts.getOrDefault(InspectionStatus.FAILED, 0L);
        long scheduled = counts.getOrDefault(InspectionStatus.SCHEDULED, 0L);
        BigDecimal rejected = nz(inspectionRepository.sumRejectedBetween(range.from(), range.to()));
        return new AnalyticsDtos.QualityReport(range.from(), range.to(), total, passed, failed, scheduled,
                percent(BigDecimal.valueOf(passed), BigDecimal.valueOf(passed + failed)), rejected,
                percent(BigDecimal.valueOf(failed), BigDecimal.valueOf(total)),
                defects(range.from(), range.to()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AnalyticsDtos.MachineUtilizationRow> machineUtilization(LocalDate from, LocalDate to) {
        DateRange range = validateRange(from, to);
        Instant start = startOf(range.from());
        Instant end = endOf(range.to());
        long periodMinutes = Math.max(1, minutesBetween(start, end));
        Map<Long, Long> downtimeMap = new HashMap<>();
        for (Object[] row : downtimeRepository.downtimeByMachine(start, end)) {
            downtimeMap.put(((Number) row[0]).longValue(), nzLong(row[2]));
        }
        List<AnalyticsDtos.MachineUtilizationRow> rows = new ArrayList<>();
        for (Machine machine : machineRepository.findAll()) {
            long machineDowntime = downtimeMap.getOrDefault(machine.getId(), 0L);
            BigDecimal utilization = clamp(HUNDRED.subtract(
                    percent(BigDecimal.valueOf(machineDowntime), BigDecimal.valueOf(periodMinutes))));
            rows.add(new AnalyticsDtos.MachineUtilizationRow(machine.getId(), machine.getCode(), machine.getName(),
                    machine.getProductionLine() == null ? null : machine.getProductionLine().getName(),
                    machine.getStatus().name(), machineDowntime, utilization));
        }
        rows.sort((a, b) -> a.utilizationPercentage().compareTo(b.utilizationPercentage()));
        return rows;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AnalyticsDtos.ShiftPerformanceRow> shiftPerformance(LocalDate from, LocalDate to) {
        DateRange range = validateRange(from, to);
        Map<String, long[]> attendance = attendanceByShift(range.from(), range.to());
        List<AnalyticsDtos.ShiftPerformanceRow> rows = new ArrayList<>();
        for (Object[] row : productionLogRepository.shiftPerformance(range.from(), range.to())) {
            String code = String.valueOf(row[0]);
            BigDecimal produced = decimal(row[2]);
            BigDecimal rejected = decimal(row[3]);
            long[] values = attendance.getOrDefault(code, new long[]{0, 0});
            rows.add(new AnalyticsDtos.ShiftPerformanceRow(code, String.valueOf(row[1]), produced, rejected,
                    percent(rejected, produced), values[0], values[1]));
        }
        return rows;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AnalyticsDtos.InventoryConsumptionRow> materialConsumption(LocalDate from, LocalDate to) {
        DateRange range = validateRange(from, to);
        return inventoryTransactionRepository.materialConsumption(startOf(range.from()), endOf(range.to())).stream()
                .map(row -> new AnalyticsDtos.InventoryConsumptionRow(((Number) row[0]).longValue(),
                        String.valueOf(row[1]), String.valueOf(row[2]), String.valueOf(row[3]), decimal(row[4])))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AnalyticsDtos.MonthlyReport monthlyReport(int year, int month) {
        YearMonth yearMonth;
        try {
            yearMonth = YearMonth.of(year, month);
        } catch (RuntimeException ex) {
            throw new BusinessException("Invalid year or month");
        }
        LocalDate from = yearMonth.atDay(1);
        LocalDate to = yearMonth.atEndOfMonth();
        Instant start = startOf(from);
        Instant end = endOf(to);
        BigDecimal produced = nz(productionLogRepository.sumProducedBetween(from, to));
        BigDecimal rejected = nz(productionLogRepository.sumRejectedBetween(from, to));
        BigDecimal planned = nz(scheduleRepository.sumPlannedBetween(from, to));
        long downtimeMinutes = nzLong(downtimeRepository.sumDowntimeMinutes(start, end));
        long totalMachines = machineRepository.count();
        BigDecimal periodMinutes = BigDecimal.valueOf(totalMachines)
                .multiply(BigDecimal.valueOf(minutesBetween(start, end)));
        BigDecimal downtimePercentage = percent(BigDecimal.valueOf(downtimeMinutes), periodMinutes);
        long completedWorkOrders = workOrderRepository.countByStatusAndActualEndBetween(
                WorkOrderStatus.COMPLETED, start, end);
        Map<InspectionStatus, Long> inspectionCounts = inspectionStatusCounts(from, to);
        long inspections = inspectionCounts.values().stream().mapToLong(Long::longValue).sum();
        long failures = inspectionCounts.getOrDefault(InspectionStatus.FAILED, 0L);
        return new AnalyticsDtos.MonthlyReport(yearMonth.getYear(), yearMonth.getMonthValue(), from, to, produced,
                rejected, planned, percent(produced, planned), percent(rejected, produced),
                percent(BigDecimal.valueOf(failures), BigDecimal.valueOf(inspections)),
                downtimePercentage, clamp(HUNDRED.subtract(downtimePercentage)), completedWorkOrders, inspections,
                failures, dailyTrend(from, to), linePerformance(from, to), shiftPerformanceKpi(from, to),
                downtimeByMachine(start, end), materialConsumption(from, to));
    }

    private List<AnalyticsDtos.TrendPoint> dailyTrend(LocalDate from, LocalDate to) {
        Map<LocalDate, BigDecimal[]> values = new TreeMap<>();
        for (Object[] row : productionLogRepository.dailyProduction(from, to)) {
            LocalDate date = (LocalDate) row[0];
            BigDecimal[] entry = values.computeIfAbsent(date, key -> new BigDecimal[]{
                    BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO});
            entry[0] = decimal(row[1]);
            entry[1] = decimal(row[2]);
        }
        for (Object[] row : scheduleRepository.dailyPlanVsActual(from, to)) {
            LocalDate date = (LocalDate) row[0];
            BigDecimal[] entry = values.computeIfAbsent(date, key -> new BigDecimal[]{
                    BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO});
            entry[2] = decimal(row[1]);
        }
        return values.entrySet().stream()
                .map(entry -> new AnalyticsDtos.TrendPoint(entry.getKey(), entry.getValue()[0],
                        entry.getValue()[1], entry.getValue()[2]))
                .toList();
    }

    private List<AnalyticsDtos.LineKpi> linePerformance(LocalDate from, LocalDate to) {
        return productionLogRepository.linePerformance(from, to).stream()
                .map(row -> new AnalyticsDtos.LineKpi(((Number) row[0]).longValue(), String.valueOf(row[1]),
                        decimal(row[2]), decimal(row[3]),
                        defectRate(decimal(row[2]), decimal(row[3]))))
                .toList();
    }

    private List<AnalyticsDtos.ShiftKpi> shiftPerformanceKpi(LocalDate from, LocalDate to) {
        return productionLogRepository.shiftPerformance(from, to).stream()
                .map(row -> new AnalyticsDtos.ShiftKpi(String.valueOf(row[0]), String.valueOf(row[1]),
                        decimal(row[2]), decimal(row[3]), defectRate(decimal(row[2]), decimal(row[3]))))
                .toList();
    }

    private List<AnalyticsDtos.DowntimeKpi> downtimeByMachine(Instant from, Instant to) {
        return downtimeRepository.downtimeByMachine(from, to).stream()
                .limit(10)
                .map(row -> new AnalyticsDtos.DowntimeKpi(((Number) row[0]).longValue(), String.valueOf(row[1]),
                        nzLong(row[2])))
                .toList();
    }

    private List<AnalyticsDtos.DefectKpi> defects(LocalDate from, LocalDate to) {
        return inspectionRepository.defectBreakdown(from, to).stream()
                .map(row -> new AnalyticsDtos.DefectKpi(String.valueOf(row[0]), ((Number) row[1]).longValue(),
                        decimal(row[2])))
                .toList();
    }

    private Map<InspectionStatus, Long> inspectionStatusCounts(LocalDate from, LocalDate to) {
        Map<InspectionStatus, Long> counts = new LinkedHashMap<>();
        for (Object[] row : inspectionRepository.countByStatusBetween(from, to)) {
            counts.put((InspectionStatus) row[0], ((Number) row[1]).longValue());
        }
        return counts;
    }

    private Map<String, long[]> attendanceByShift(LocalDate from, LocalDate to) {
        Map<String, long[]> result = new HashMap<>();
        for (Attendance attendance : attendanceRepository.findByAttendanceDateBetween(from, to)) {
            if (attendance.getShift() == null) {
                continue;
            }
            long[] values = result.computeIfAbsent(attendance.getShift().getCode(), key -> new long[]{0, 0});
            values[1]++;
            if (attendance.getStatus() == AttendanceStatus.PRESENT
                    || attendance.getStatus() == AttendanceStatus.LATE
                    || attendance.getStatus() == AttendanceStatus.HALF_DAY) {
                values[0]++;
            }
        }
        return result;
    }

    private DateRange validateRange(LocalDate from, LocalDate to) {
        LocalDate end = to == null ? LocalDate.now() : to;
        LocalDate start = from == null ? end.minusDays(29) : from;
        if (start.isAfter(end)) {
            throw new BusinessException("Start date must not be after end date");
        }
        if (start.plusYears(2).isBefore(end)) {
            throw new BusinessException("Analytics range cannot exceed two years");
        }
        return new DateRange(start, end);
    }

    private Instant startOf(LocalDate date) {
        return date.atStartOfDay().toInstant(ZoneOffset.UTC);
    }

    private Instant endOf(LocalDate date) {
        return date.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
    }

    private long minutesBetween(Instant from, Instant to) {
        return Math.max(1, java.time.Duration.between(from, to).toMinutes());
    }

    private BigDecimal percent(BigDecimal numerator, BigDecimal denominator) {
        if (denominator == null || denominator.signum() == 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return nz(numerator).multiply(HUNDRED).divide(denominator, 2, RoundingMode.HALF_UP);
    }

    private BigDecimal defectRate(BigDecimal produced, BigDecimal rejected) {
        return percent(rejected, produced.add(rejected));
    }

    private BigDecimal clamp(BigDecimal value) {
        if (value.signum() < 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        if (value.compareTo(HUNDRED) > 0) {
            return HUNDRED.setScale(2, RoundingMode.HALF_UP);
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private BigDecimal decimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal bigDecimal) {
            return bigDecimal;
        }
        return new BigDecimal(value.toString());
    }

    private long nzLong(Object value) {
        return value == null ? 0 : ((Number) value).longValue();
    }

    private record DateRange(LocalDate from, LocalDate to) {
    }
}
