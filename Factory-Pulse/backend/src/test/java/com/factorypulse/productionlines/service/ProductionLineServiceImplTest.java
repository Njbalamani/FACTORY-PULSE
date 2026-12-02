package com.factorypulse.productionlines.service;

import com.factorypulse.audit.service.AuditService;
import com.factorypulse.common.enums.LineStatus;
import com.factorypulse.common.enums.ProductionSource;
import com.factorypulse.common.enums.WorkOrderStatus;
import com.factorypulse.common.exception.BusinessException;
import com.factorypulse.common.exception.ResourceNotFoundException;
import com.factorypulse.employees.entity.Employee;
import com.factorypulse.employees.repository.EmployeeRepository;
import com.factorypulse.machines.entity.Machine;
import com.factorypulse.machines.repository.MachineRepository;
import com.factorypulse.productionlines.dto.LineDtos;
import com.factorypulse.productionlines.entity.ProductionLine;
import com.factorypulse.productionlines.entity.ProductionLog;
import com.factorypulse.productionlines.repository.ProductionLineRepository;
import com.factorypulse.productionlines.repository.ProductionLogRepository;
import com.factorypulse.shifts.repository.ShiftRepository;
import com.factorypulse.workorders.entity.WorkOrder;
import com.factorypulse.workorders.repository.WorkOrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductionLineServiceImplTest {

    @Mock private ProductionLineRepository lineRepository;
    @Mock private ProductionLogRepository logRepository;
    @Mock private MachineRepository machineRepository;
    @Mock private WorkOrderRepository workOrderRepository;
    @Mock private ShiftRepository shiftRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private AuditService auditService;

    @InjectMocks private ProductionLineServiceImpl service;

    private final Pageable pageable = PageRequest.of(0, 10);
    private ProductionLine line;
    private Employee supervisor;
    private WorkOrder workOrder;

    @BeforeEach
    void setUp() {
        line = new ProductionLine();
        line.setId(3L);
        line.setCode("L1");
        line.setName("Line 1");
        line.setLocation("Hall A");
        line.setCapacityPerHour(BigDecimal.valueOf(100));
        line.setStatus(LineStatus.ACTIVE);

        supervisor = new Employee();
        supervisor.setId(9L);
        supervisor.setFirstName("Ann");
        supervisor.setLastName("Lee");
        supervisor.setEmployeeCode("E1");

        workOrder = new WorkOrder();
        workOrder.setId(11L);
        workOrder.setOrderNumber("WO-1");
    }

    private LineDtos.LineRequest lineRequest(String code, String name, LineStatus status, Long supervisorId) {
        return new LineDtos.LineRequest(code, name, "Hall A", BigDecimal.valueOf(100), status, supervisorId, "desc");
    }

    private ProductionLog log(BigDecimal produced, BigDecimal rejected, ProductionSource source) {
        ProductionLog log = new ProductionLog();
        log.setId(20L);
        log.setWorkOrder(workOrder);
        log.setProductionLine(line);
        log.setProductionDate(LocalDate.now());
        log.setQuantityProduced(produced);
        log.setQuantityRejected(rejected);
        log.setSource(source);
        return log;
    }

    @Test
    void searchTrimsTermAndMaps() {
        when(lineRepository.search("Line", pageable)).thenReturn(new PageImpl<>(List.of(line), pageable, 1));

        LineDtos.LineResponse response = service.search("  Line  ", pageable).content().get(0);

        assertThat(response.code()).isEqualTo("L1");
        assertThat(response.capacityPerHour()).isEqualByComparingTo(BigDecimal.valueOf(100));
    }

    @Test
    void getRejectsMissing() {
        when(lineRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(99L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createRejectsDuplicateCode() {
        when(lineRepository.existsByCodeIgnoreCase("L1")).thenReturn(true);

        assertThatThrownBy(() -> service.create(lineRequest("L1", "Line", LineStatus.ACTIVE, null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void createPersistsAndResolvesSupervisor() {
        when(lineRepository.existsByCodeIgnoreCase(" L1 ")).thenReturn(false);
        when(employeeRepository.findById(9L)).thenReturn(Optional.of(supervisor));
        when(lineRepository.save(any(ProductionLine.class))).thenAnswer(inv -> {
            ProductionLine saved = inv.getArgument(0);
            saved.setId(4L);
            return saved;
        });

        LineDtos.LineResponse response = service.create(lineRequest(" L1 ", "Line 1", LineStatus.ACTIVE, 9L));

        assertThat(response.id()).isEqualTo(4L);
        assertThat(response.code()).isEqualTo("L1");
        assertThat(response.supervisorId()).isEqualTo(9L);
    }

    @Test
    void createRejectsMissingSupervisor() {
        when(lineRepository.existsByCodeIgnoreCase("L1")).thenReturn(false);
        when(employeeRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(lineRequest("L1", "Line", LineStatus.ACTIVE, 9L)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateRejectsDuplicateCodeChange() {
        when(lineRepository.findById(3L)).thenReturn(Optional.of(line));
        when(lineRepository.existsByCodeIgnoreCase("L2")).thenReturn(true);

        assertThatThrownBy(() -> service.update(3L, lineRequest("L2", "Line", LineStatus.IDLE, null)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void updateAppliesChanges() {
        when(lineRepository.findById(3L)).thenReturn(Optional.of(line));
        when(lineRepository.existsByCodeIgnoreCase("L2")).thenReturn(false);

        LineDtos.LineResponse response = service.update(3L, lineRequest("L2", "New name", LineStatus.IDLE, null));

        assertThat(response.code()).isEqualTo("L2");
        assertThat(response.name()).isEqualTo("New name");
        assertThat(response.status()).isEqualTo(LineStatus.IDLE);
    }

    @Test
    void deleteStopsLine() {
        when(lineRepository.findById(3L)).thenReturn(Optional.of(line));

        service.delete(3L);

        assertThat(line.getStatus()).isEqualTo(LineStatus.STOPPED);
        verify(lineRepository).save(line);
    }

    @Test
    void liveComputesTotalsAndMachineViews() {
        when(lineRepository.findById(3L)).thenReturn(Optional.of(line));
        when(logRepository.findByProductionLineIdAndProductionDateOrderByRecordedAtDesc(3L, LocalDate.now()))
                .thenReturn(List.of(log(BigDecimal.valueOf(30), BigDecimal.valueOf(2), ProductionSource.MANUAL)));
        when(shiftRepository.findByActiveTrueOrderByStartTimeAsc()).thenReturn(List.of());
        Machine machine = new Machine();
        machine.setId(5L);
        machine.setCode("M1");
        machine.setName("Machine 1");
        when(machineRepository.findByProductionLineId(3L)).thenReturn(List.of(machine));
        when(workOrderRepository.findByProductionLineIdAndStatus(3L, WorkOrderStatus.IN_PROGRESS))
                .thenReturn(List.of());

        LineDtos.LiveLineResponse response = service.live(3L);

        assertThat(response.todayProduced()).isEqualByComparingTo(BigDecimal.valueOf(30));
        assertThat(response.todayRejected()).isEqualByComparingTo(BigDecimal.valueOf(2));
        assertThat(response.actualSpeedPerHour()).isEqualByComparingTo(BigDecimal.valueOf(3.75));
        assertThat(response.currentShift()).isNull();
        assertThat(response.machines()).hasSize(1);
        assertThat(response.simulated()).isFalse();
    }

    @Test
    void liveMarksTelemetryAsSimulated() {
        when(lineRepository.findById(3L)).thenReturn(Optional.of(line));
        when(logRepository.findByProductionLineIdAndProductionDateOrderByRecordedAtDesc(3L, LocalDate.now()))
                .thenReturn(List.of(log(BigDecimal.ONE, BigDecimal.ZERO, ProductionSource.SIMULATED)));
        when(shiftRepository.findByActiveTrueOrderByStartTimeAsc()).thenReturn(List.of());
        when(machineRepository.findByProductionLineId(3L)).thenReturn(List.of());
        when(workOrderRepository.findByProductionLineIdAndStatus(3L, WorkOrderStatus.IN_PROGRESS))
                .thenReturn(List.of());

        assertThat(service.live(3L).simulated()).isTrue();
    }

    @Test
    void allLiveMapsEveryLine() {
        ProductionLine second = new ProductionLine();
        second.setId(4L);
        second.setCode("L2");
        second.setName("Line 2");
        second.setCapacityPerHour(BigDecimal.TEN);
        second.setStatus(LineStatus.IDLE);
        when(lineRepository.findAll()).thenReturn(List.of(line, second));
        when(lineRepository.findById(3L)).thenReturn(Optional.of(line));
        when(lineRepository.findById(4L)).thenReturn(Optional.of(second));
        when(logRepository.findByProductionLineIdAndProductionDateOrderByRecordedAtDesc(any(), any()))
                .thenReturn(List.of());
        when(shiftRepository.findByActiveTrueOrderByStartTimeAsc()).thenReturn(List.of());
        when(machineRepository.findByProductionLineId(any())).thenReturn(List.of());
        when(workOrderRepository.findByProductionLineIdAndStatus(any(), eq(WorkOrderStatus.IN_PROGRESS)))
                .thenReturn(List.of());

        assertThat(service.allLive()).hasSize(2);
    }

    @Test
    void logsRequireExistingLine() {
        when(lineRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.logs(99L, LocalDate.now())).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void logsUsesProvidedDate() {
        when(lineRepository.findById(3L)).thenReturn(Optional.of(line));
        LocalDate date = LocalDate.now().minusDays(2);
        when(logRepository.findByProductionLineIdAndProductionDateOrderByRecordedAtDesc(3L, date))
                .thenReturn(List.of(log(BigDecimal.ONE, BigDecimal.ZERO, ProductionSource.MANUAL)));

        assertThat(service.logs(3L, date)).hasSize(1)
                .first().extracting(LineDtos.ProductionLogResponse::orderNumber).isEqualTo("WO-1");
    }

    @Test
    void recentLogsMapsLatestEntries() {
        when(logRepository.findTop20ByOrderByRecordedAtDesc())
                .thenReturn(List.of(log(BigDecimal.ONE, BigDecimal.ZERO, ProductionSource.MANUAL)));

        assertThat(service.recentLogs()).hasSize(1);
    }
}
