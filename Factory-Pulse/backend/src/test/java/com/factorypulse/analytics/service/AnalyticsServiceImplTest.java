package com.factorypulse.analytics.service;

import com.factorypulse.analytics.dto.AnalyticsDtos;
import com.factorypulse.common.enums.AttendanceStatus;
import com.factorypulse.common.enums.InspectionStatus;
import com.factorypulse.common.enums.LineStatus;
import com.factorypulse.common.enums.MachineStatus;
import com.factorypulse.common.enums.WorkOrderStatus;
import com.factorypulse.common.exception.BusinessException;
import com.factorypulse.inventory.repository.InventoryTransactionRepository;
import com.factorypulse.machines.entity.Machine;
import com.factorypulse.machines.repository.MachineDowntimeRepository;
import com.factorypulse.machines.repository.MachineRepository;
import com.factorypulse.maintenance.repository.MaintenanceOrderRepository;
import com.factorypulse.materials.repository.RawMaterialRepository;
import com.factorypulse.production.repository.ProductionScheduleRepository;
import com.factorypulse.productionlines.entity.ProductionLine;
import com.factorypulse.productionlines.repository.ProductionLineRepository;
import com.factorypulse.productionlines.repository.ProductionLogRepository;
import com.factorypulse.quality.repository.CorrectiveActionRepository;
import com.factorypulse.quality.repository.InspectionRepository;
import com.factorypulse.shifts.entity.Attendance;
import com.factorypulse.shifts.entity.Shift;
import com.factorypulse.shifts.repository.AttendanceRepository;
import com.factorypulse.workorders.repository.WorkOrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceImplTest {

    @Mock private ProductionLogRepository productionLogRepository;
    @Mock private ProductionScheduleRepository scheduleRepository;
    @Mock private WorkOrderRepository workOrderRepository;
    @Mock private MachineRepository machineRepository;
    @Mock private MachineDowntimeRepository downtimeRepository;
    @Mock private ProductionLineRepository lineRepository;
    @Mock private MaintenanceOrderRepository maintenanceRepository;
    @Mock private RawMaterialRepository rawMaterialRepository;
    @Mock private InspectionRepository inspectionRepository;
    @Mock private CorrectiveActionRepository correctiveActionRepository;
    @Mock private InventoryTransactionRepository inventoryTransactionRepository;
    @Mock private AttendanceRepository attendanceRepository;

    @InjectMocks private AnalyticsServiceImpl service;

    private final LocalDate today = LocalDate.now();

    @BeforeEach
    void setUp() {
        // fixture-free; individual tests stub only what they exercise
    }

    @Test
    void dashboardRejectsStartAfterEnd() {
        assertThatThrownBy(() -> service.dashboard(today, today.minusDays(1)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Start date");
    }

    @Test
    void dashboardRejectsRangeLongerThanTwoYears() {
        assertThatThrownBy(() -> service.dashboard(LocalDate.of(2024, 1, 1), LocalDate.of(2026, 6, 1)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("two years");
    }

    @Test
    void dashboardDefaultsToLastThirtyDays() {
        AnalyticsDtos.DashboardResponse response = service.dashboard(null, null);

        assertThat(response.to()).isEqualTo(today);
        assertThat(response.from()).isEqualTo(today.minusDays(29));
        assertThat(response.totalProduced()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(response.totalPlanned()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(response.machineUtilizationPercentage()).isEqualByComparingTo(BigDecimal.valueOf(100));
        assertThat(response.telemetrySimulated()).isFalse();
    }

    @Test
    void dashboardAggregatesKpis() {
        when(productionLogRepository.sumProducedBetween(today.minusDays(1), today))
                .thenReturn(BigDecimal.valueOf(100));
        when(productionLogRepository.sumRejectedBetween(today.minusDays(1), today))
                .thenReturn(BigDecimal.valueOf(5));
        when(scheduleRepository.sumPlannedBetween(today.minusDays(1), today))
                .thenReturn(BigDecimal.valueOf(200));
        when(downtimeRepository.sumDowntimeMinutes(any(), any())).thenReturn(60L);
        when(machineRepository.count()).thenReturn(2L);
        when(machineRepository.countByStatus(MachineStatus.BREAKDOWN)).thenReturn(1L);
        when(machineRepository.countByStatus(MachineStatus.UNDER_MAINTENANCE)).thenReturn(1L);
        when(workOrderRepository.countByStatusIn(any())).thenReturn(3L);
        when(workOrderRepository.countByStatus(WorkOrderStatus.IN_PROGRESS)).thenReturn(1L);
        when(lineRepository.findByStatus(LineStatus.ACTIVE)).thenReturn(List.of(new ProductionLine()));
        when(maintenanceRepository.countByStatusIn(any())).thenReturn(2L);
        when(rawMaterialRepository.countLowStock()).thenReturn(4L);
        when(inspectionRepository.countByStatus(InspectionStatus.SCHEDULED)).thenReturn(2L);
        when(inspectionRepository.countByStatus(InspectionStatus.IN_PROGRESS)).thenReturn(1L);
        when(correctiveActionRepository.countByStatus(any())).thenReturn(1L, 2L);

        AnalyticsDtos.DashboardResponse response = service.dashboard(today.minusDays(1), today);

        assertThat(response.totalProduced()).isEqualByComparingTo(BigDecimal.valueOf(100));
        assertThat(response.totalRejected()).isEqualByComparingTo(BigDecimal.valueOf(5));
        assertThat(response.totalPlanned()).isEqualByComparingTo(BigDecimal.valueOf(200));
        assertThat(response.targetAchievementPercentage()).isEqualByComparingTo(BigDecimal.valueOf(50));
        assertThat(response.rejectionPercentage()).isEqualByComparingTo(BigDecimal.valueOf(5));
        assertThat(response.defectRatePercentage()).isEqualByComparingTo(BigDecimal.valueOf(4.76));
        assertThat(response.totalDowntimeMinutes()).isEqualTo(60L);
        assertThat(response.downtimePercentage()).isEqualByComparingTo(BigDecimal.valueOf(1.04));
        assertThat(response.machineUtilizationPercentage()).isEqualByComparingTo(BigDecimal.valueOf(98.96));
        assertThat(response.totalMachines()).isEqualTo(2L);
        assertThat(response.activeWorkOrders()).isEqualTo(3L);
        assertThat(response.inProgressWorkOrders()).isEqualTo(1L);
        assertThat(response.activeLines()).isEqualTo(1L);
        assertThat(response.machinesDown()).isEqualTo(2L);
        assertThat(response.openMaintenanceOrders()).isEqualTo(2L);
        assertThat(response.lowStockItems()).isEqualTo(4L);
        assertThat(response.pendingInspections()).isEqualTo(3L);
        assertThat(response.openCorrectiveActions()).isEqualTo(3L);
    }

    @Test
    void qualityReportComputesPassRate() {
        when(inspectionRepository.countByStatusBetween(today, today)).thenReturn(List.<Object[]>of(
                new Object[]{InspectionStatus.PASSED, 8L},
                new Object[]{InspectionStatus.FAILED, 2L},
                new Object[]{InspectionStatus.SCHEDULED, 5L}));
        when(inspectionRepository.sumRejectedBetween(today, today)).thenReturn(BigDecimal.valueOf(3));

        AnalyticsDtos.QualityReport report = service.qualityReport(today, today);

        assertThat(report.totalInspections()).isEqualTo(15L);
        assertThat(report.passed()).isEqualTo(8L);
        assertThat(report.failed()).isEqualTo(2L);
        assertThat(report.scheduled()).isEqualTo(5L);
        assertThat(report.passRatePercentage()).isEqualByComparingTo(BigDecimal.valueOf(80));
        assertThat(report.rejectedQuantity()).isEqualByComparingTo(BigDecimal.valueOf(3));
        assertThat(report.defectRatePercentage()).isEqualByComparingTo(BigDecimal.valueOf(13.33));
    }

    @Test
    void machineUtilizationComputesAndSortsByUtilization() {
        Machine first = new Machine();
        first.setId(1L);
        first.setCode("M1");
        first.setName("Machine 1");
        Machine second = new Machine();
        second.setId(2L);
        second.setCode("M2");
        second.setName("Machine 2");
        when(machineRepository.findAll()).thenReturn(List.of(first, second));
        when(downtimeRepository.downtimeByMachine(any(), any())).thenReturn(List.<Object[]>of(
                new Object[]{1L, "Machine 1", 100L},
                new Object[]{2L, "Machine 2", 0L}));

        List<AnalyticsDtos.MachineUtilizationRow> rows = service.machineUtilization(today, today);

        assertThat(rows).hasSize(2);
        assertThat(rows.get(0).machineId()).isEqualTo(1L);
        assertThat(rows.get(0).downtimeMinutes()).isEqualTo(100L);
        assertThat(rows.get(0).utilizationPercentage()).isEqualByComparingTo(BigDecimal.valueOf(93.06));
        assertThat(rows.get(1).machineId()).isEqualTo(2L);
        assertThat(rows.get(1).utilizationPercentage()).isEqualByComparingTo(BigDecimal.valueOf(100));
    }

    @Test
    void materialConsumptionMapsRows() {
        when(inventoryTransactionRepository.materialConsumption(any(), any())).thenReturn(List.<Object[]>of(
                new Object[]{7L, "RM-1", "Steel", "kg", new BigDecimal("12.5")}));

        AnalyticsDtos.InventoryConsumptionRow row = service.materialConsumption(today, today).get(0);

        assertThat(row.materialId()).isEqualTo(7L);
        assertThat(row.materialCode()).isEqualTo("RM-1");
        assertThat(row.materialName()).isEqualTo("Steel");
        assertThat(row.unit()).isEqualTo("kg");
        assertThat(row.consumedQuantity()).isEqualByComparingTo(new BigDecimal("12.5"));
    }

    @Test
    void monthlyReportRejectsInvalidMonth() {
        assertThatThrownBy(() -> service.monthlyReport(2024, 13))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Invalid year or month");
    }

    @Test
    void monthlyReportUsesCalendarMonthBoundaries() {
        AnalyticsDtos.MonthlyReport report = service.monthlyReport(2024, 2);

        assertThat(report.year()).isEqualTo(2024);
        assertThat(report.month()).isEqualTo(2);
        assertThat(report.periodStart()).isEqualTo(LocalDate.of(2024, 2, 1));
        assertThat(report.periodEnd()).isEqualTo(LocalDate.of(2024, 2, 29));
        assertThat(report.totalProduced()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(report.completedWorkOrders()).isZero();
    }

    @Test
    void shiftPerformanceJoinsAttendanceByShiftCode() {
        Shift morning = new Shift();
        morning.setId(1L);
        morning.setCode("S1");
        morning.setName("Morning");
        when(productionLogRepository.shiftPerformance(today, today)).thenReturn(List.<Object[]>of(
                new Object[]{"S1", "Morning", new BigDecimal("80"), new BigDecimal("4")}));
        when(attendanceRepository.findByAttendanceDateBetween(today, today)).thenReturn(List.of(
                attendance(morning, AttendanceStatus.PRESENT),
                attendance(morning, AttendanceStatus.LATE),
                attendance(morning, AttendanceStatus.ABSENT),
                attendance(null, AttendanceStatus.PRESENT)));

        AnalyticsDtos.ShiftPerformanceRow row = service.shiftPerformance(today, today).get(0);

        assertThat(row.shiftCode()).isEqualTo("S1");
        assertThat(row.produced()).isEqualByComparingTo(BigDecimal.valueOf(80));
        assertThat(row.rejected()).isEqualByComparingTo(BigDecimal.valueOf(4));
        assertThat(row.rejectionPercentage()).isEqualByComparingTo(BigDecimal.valueOf(5));
        assertThat(row.attendancePresent()).isEqualTo(2L);
        assertThat(row.attendanceTotal()).isEqualTo(3L);
    }

    private Attendance attendance(Shift shift, AttendanceStatus status) {
        Attendance attendance = new Attendance();
        attendance.setShift(shift);
        attendance.setStatus(status);
        attendance.setAttendanceDate(today);
        return attendance;
    }
}
