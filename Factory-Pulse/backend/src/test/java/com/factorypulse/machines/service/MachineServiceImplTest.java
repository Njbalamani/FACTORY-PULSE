package com.factorypulse.machines.service;

import com.factorypulse.audit.service.AuditService;
import com.factorypulse.common.enums.DowntimeCategory;
import com.factorypulse.common.enums.MachineStatus;
import com.factorypulse.common.exception.BusinessException;
import com.factorypulse.common.exception.ResourceNotFoundException;
import com.factorypulse.employees.entity.Employee;
import com.factorypulse.employees.repository.EmployeeRepository;
import com.factorypulse.machines.dto.MachineDtos;
import com.factorypulse.machines.entity.Machine;
import com.factorypulse.machines.entity.MachineDowntime;
import com.factorypulse.machines.repository.MachineDowntimeRepository;
import com.factorypulse.machines.repository.MachineRepository;
import com.factorypulse.productionlines.entity.ProductionLine;
import com.factorypulse.productionlines.repository.ProductionLineRepository;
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
import java.time.Duration;
import java.time.Instant;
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
class MachineServiceImplTest {

    @Mock private MachineRepository machineRepository;
    @Mock private MachineDowntimeRepository downtimeRepository;
    @Mock private ProductionLineRepository lineRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private AuditService auditService;

    @InjectMocks private MachineServiceImpl service;

    private final Pageable pageable = PageRequest.of(0, 10);
    private Machine machine;
    private ProductionLine line;
    private Employee reporter;

    @BeforeEach
    void setUp() {
        machine = new Machine();
        machine.setId(1L);
        machine.setCode("M1");
        machine.setName("Press");
        machine.setType("PRESS");
        machine.setSerialNumber("SN-1");
        machine.setStatus(MachineStatus.AVAILABLE);
        machine.setAvailabilityTarget(BigDecimal.valueOf(95));

        line = new ProductionLine();
        line.setId(3L);
        line.setName("Line 1");

        reporter = new Employee();
        reporter.setId(9L);
        reporter.setFirstName("Ann");
        reporter.setLastName("Lee");
    }

    private MachineDtos.MachineRequest machineRequest(String code, String serial, Long lineId, BigDecimal target) {
        return new MachineDtos.MachineRequest(code, "Press", "PRESS", "ACME", "X1", serial, lineId,
                BigDecimal.valueOf(120), MachineStatus.AVAILABLE, target, null, null, null, "note");
    }

    private MachineDowntime downtime(Instant start, Instant end, Long duration) {
        MachineDowntime downtime = new MachineDowntime();
        downtime.setId(5L);
        downtime.setMachine(machine);
        downtime.setReason("jam");
        downtime.setCategory(DowntimeCategory.UNPLANNED);
        downtime.setStartTime(start);
        downtime.setEndTime(end);
        downtime.setDurationMinutes(duration);
        return downtime;
    }

    @Test
    void searchTrimsAndMaps() {
        when(machineRepository.filter("M1", null, null, pageable))
                .thenReturn(new PageImpl<>(List.of(machine), pageable, 1));

        assertThat(service.search(" M1 ", null, null, pageable).content()).hasSize(1);
    }

    @Test
    void getRejectsMissing() {
        when(machineRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(99L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createRejectsDuplicateCode() {
        when(machineRepository.existsByCodeIgnoreCase("M1")).thenReturn(true);

        assertThatThrownBy(() -> service.create(machineRequest("M1", "SN-1", null, null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("code already exists");
    }

    @Test
    void createRejectsDuplicateSerial() {
        when(machineRepository.existsByCodeIgnoreCase("M1")).thenReturn(false);
        when(machineRepository.existsBySerialNumberIgnoreCase("SN-1")).thenReturn(true);

        assertThatThrownBy(() -> service.create(machineRequest("M1", "SN-1", null, null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("serial number already exists");
    }

    @Test
    void createAppliesDefaultsAndLine() {
        when(machineRepository.existsByCodeIgnoreCase(" M1 ")).thenReturn(false);
        when(machineRepository.existsBySerialNumberIgnoreCase(" SN-1 ")).thenReturn(false);
        when(lineRepository.findById(3L)).thenReturn(Optional.of(line));
        when(machineRepository.save(any(Machine.class))).thenAnswer(inv -> {
            Machine saved = inv.getArgument(0);
            saved.setId(2L);
            return saved;
        });

        MachineDtos.MachineResponse response = service.create(machineRequest(" M1 ", " SN-1 ", 3L, null));

        assertThat(response.id()).isEqualTo(2L);
        assertThat(response.code()).isEqualTo("M1");
        assertThat(response.lineId()).isEqualTo(3L);
        assertThat(response.availabilityTarget()).isEqualByComparingTo(BigDecimal.valueOf(95));
    }

    @Test
    void createRejectsMissingLine() {
        when(machineRepository.existsByCodeIgnoreCase("M1")).thenReturn(false);
        when(machineRepository.existsBySerialNumberIgnoreCase("SN-1")).thenReturn(false);
        when(lineRepository.findById(3L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(machineRequest("M1", "SN-1", 3L, null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateRejectsDuplicateSerialChange() {
        when(machineRepository.findById(1L)).thenReturn(Optional.of(machine));
        when(machineRepository.existsBySerialNumberIgnoreCase("SN-2")).thenReturn(true);

        assertThatThrownBy(() -> service.update(1L, machineRequest("M1", "SN-2", null, null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("serial number already exists");
    }

    @Test
    void updateAppliesChanges() {
        when(machineRepository.findById(1L)).thenReturn(Optional.of(machine));

        MachineDtos.MachineResponse response = service.update(1L, machineRequest("M1", "SN-1", null, null));

        assertThat(response.name()).isEqualTo("Press");
        verify(machineRepository).save(machine);
    }

    @Test
    void deleteMarksMachineOffline() {
        when(machineRepository.findById(1L)).thenReturn(Optional.of(machine));

        service.delete(1L);

        assertThat(machine.getStatus()).isEqualTo(MachineStatus.OFFLINE);
        verify(machineRepository).save(machine);
    }

    @Test
    void changeStatusRejectsBreakdownWithoutOpenDowntime() {
        when(machineRepository.findById(1L)).thenReturn(Optional.of(machine));
        when(downtimeRepository.findFirstByMachineIdAndEndTimeIsNullOrderByStartTimeDesc(1L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.changeStatus(1L,
                new MachineDtos.MachineStatusRequest(MachineStatus.BREAKDOWN)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Record a downtime event");
    }

    @Test
    void changeStatusAllowsBreakdownWithOpenDowntime() {
        when(machineRepository.findById(1L)).thenReturn(Optional.of(machine));
        when(downtimeRepository.findFirstByMachineIdAndEndTimeIsNullOrderByStartTimeDesc(1L))
                .thenReturn(Optional.of(downtime(Instant.now(), null, null)));

        MachineDtos.MachineResponse response = service.changeStatus(1L,
                new MachineDtos.MachineStatusRequest(MachineStatus.BREAKDOWN));

        assertThat(response.status()).isEqualTo(MachineStatus.BREAKDOWN);
    }

    @Test
    void changeStatusUpdatesWithoutDowntimeForOtherStates() {
        when(machineRepository.findById(1L)).thenReturn(Optional.of(machine));

        service.changeStatus(1L, new MachineDtos.MachineStatusRequest(MachineStatus.RUNNING));

        assertThat(machine.getStatus()).isEqualTo(MachineStatus.RUNNING);
        verify(downtimeRepository, never()).findFirstByMachineIdAndEndTimeIsNullOrderByStartTimeDesc(any());
    }

    @Test
    void reportDowntimeRejectsAlreadyOpenEvent() {
        when(machineRepository.findById(1L)).thenReturn(Optional.of(machine));
        when(downtimeRepository.findFirstByMachineIdAndEndTimeIsNullOrderByStartTimeDesc(1L))
                .thenReturn(Optional.of(downtime(Instant.now(), null, null)));

        assertThatThrownBy(() -> service.reportDowntime(1L, new MachineDtos.DowntimeRequest(
                "jam", DowntimeCategory.UNPLANNED, null, null, null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("open downtime");
    }

    @Test
    void reportMaintenanceDowntimeSetsUnderMaintenance() {
        when(machineRepository.findById(1L)).thenReturn(Optional.of(machine));
        when(downtimeRepository.findFirstByMachineIdAndEndTimeIsNullOrderByStartTimeDesc(1L))
                .thenReturn(Optional.empty());

        MachineDtos.DowntimeResponse response = service.reportDowntime(1L, new MachineDtos.DowntimeRequest(
                "service", DowntimeCategory.MAINTENANCE, null, null, "planned"));

        assertThat(response.startTime()).isNotNull();
        assertThat(response.reportedBy()).isNull();
        assertThat(machine.getStatus()).isEqualTo(MachineStatus.UNDER_MAINTENANCE);
        verify(downtimeRepository).save(any(MachineDowntime.class));
        verify(machineRepository).save(machine);
    }

    @Test
    void reportUnplannedDowntimeSetsBreakdown() {
        when(machineRepository.findById(1L)).thenReturn(Optional.of(machine));
        when(downtimeRepository.findFirstByMachineIdAndEndTimeIsNullOrderByStartTimeDesc(1L))
                .thenReturn(Optional.empty());

        service.reportDowntime(1L, new MachineDtos.DowntimeRequest(
                "crash", DowntimeCategory.UNPLANNED, null, null, null));

        assertThat(machine.getStatus()).isEqualTo(MachineStatus.BREAKDOWN);
    }

    @Test
    void reportDowntimeRejectsMissingReporter() {
        when(machineRepository.findById(1L)).thenReturn(Optional.of(machine));
        when(downtimeRepository.findFirstByMachineIdAndEndTimeIsNullOrderByStartTimeDesc(1L))
                .thenReturn(Optional.empty());
        when(employeeRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.reportDowntime(1L, new MachineDtos.DowntimeRequest(
                "crash", DowntimeCategory.UNPLANNED, null, 9L, null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void endDowntimeRejectsAlreadyClosedEvent() {
        when(downtimeRepository.findById(5L))
                .thenReturn(Optional.of(downtime(Instant.now().minusSeconds(60), Instant.now(), 1L)));

        assertThatThrownBy(() -> service.endDowntime(5L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("already closed");
    }

    @Test
    void endDowntimeComputesDurationAndReleasesMachine() {
        machine.setStatus(MachineStatus.BREAKDOWN);
        MachineDowntime open = downtime(Instant.now().minus(Duration.ofMinutes(10)), null, null);
        when(downtimeRepository.findById(5L)).thenReturn(Optional.of(open));

        MachineDtos.DowntimeResponse response = service.endDowntime(5L);

        assertThat(response.endTime()).isNotNull();
        assertThat(response.durationMinutes()).isGreaterThanOrEqualTo(9L);
        assertThat(machine.getStatus()).isEqualTo(MachineStatus.AVAILABLE);
        verify(machineRepository).save(machine);
    }

    @Test
    void endDowntimeLeavesRunningMachineUntouched() {
        machine.setStatus(MachineStatus.RUNNING);
        MachineDowntime open = downtime(Instant.now().minus(Duration.ofMinutes(5)), null, null);
        when(downtimeRepository.findById(5L)).thenReturn(Optional.of(open));

        service.endDowntime(5L);

        verify(machineRepository, never()).save(machine);
    }

    @Test
    void downtimeMinutesSumsOverlappingClosedEvents() {
        Instant now = Instant.now();
        MachineDowntime overlapping = downtime(now.minus(Duration.ofMinutes(100)),
                now.minus(Duration.ofMinutes(40)), 60L);
        MachineDowntime open = downtime(now.minus(Duration.ofMinutes(50)), null, null);
        MachineDowntime recent = downtime(now.minus(Duration.ofMinutes(10)),
                now.minus(Duration.ofMinutes(5)), 5L);
        MachineDowntime tooOld = downtime(now.minus(Duration.ofMinutes(300)),
                now.minus(Duration.ofMinutes(250)), 50L);
        when(downtimeRepository.findByMachineIdOrderByStartTimeDesc(1L))
                .thenReturn(List.of(overlapping, open, recent, tooOld));

        long minutes = service.downtimeMinutes(1L, now.minus(Duration.ofMinutes(200)), now);

        assertThat(minutes).isEqualTo(65L);
    }

    @Test
    void downtimeListsEventsForMachine() {
        when(machineRepository.findById(1L)).thenReturn(Optional.of(machine));
        when(downtimeRepository.findByMachineIdOrderByStartTimeDesc(1L))
                .thenReturn(List.of(downtime(Instant.now(), Instant.now(), 1L)));

        assertThat(service.downtime(1L)).hasSize(1);
    }
}
