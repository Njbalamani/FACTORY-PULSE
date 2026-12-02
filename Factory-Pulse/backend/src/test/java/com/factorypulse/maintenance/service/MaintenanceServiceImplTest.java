package com.factorypulse.maintenance.service;

import com.factorypulse.audit.service.AuditService;
import com.factorypulse.common.enums.MachineStatus;
import com.factorypulse.common.enums.MaintenanceStatus;
import com.factorypulse.common.enums.MaintenanceType;
import com.factorypulse.common.enums.NotificationSeverity;
import com.factorypulse.common.enums.NotificationType;
import com.factorypulse.common.enums.Priority;
import com.factorypulse.common.enums.RoleName;
import com.factorypulse.common.exception.BusinessException;
import com.factorypulse.common.exception.ResourceNotFoundException;
import com.factorypulse.employees.entity.Employee;
import com.factorypulse.employees.repository.EmployeeRepository;
import com.factorypulse.machines.dto.MachineDtos;
import com.factorypulse.machines.entity.Machine;
import com.factorypulse.machines.entity.MachineDowntime;
import com.factorypulse.machines.repository.MachineDowntimeRepository;
import com.factorypulse.machines.repository.MachineRepository;
import com.factorypulse.machines.service.MachineService;
import com.factorypulse.maintenance.dto.MaintenanceDtos;
import com.factorypulse.maintenance.entity.MaintenanceOrder;
import com.factorypulse.maintenance.repository.MaintenanceOrderRepository;
import com.factorypulse.notifications.service.NotificationService;
import com.factorypulse.users.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MaintenanceServiceImplTest {

    @Mock private MaintenanceOrderRepository maintenanceRepository;
    @Mock private MachineRepository machineRepository;
    @Mock private MachineDowntimeRepository downtimeRepository;
    @Mock private MachineService machineService;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private NotificationService notificationService;
    @Mock private AuditService auditService;

    @InjectMocks private MaintenanceServiceImpl service;

    private Machine machine;
    private Employee technician;

    @BeforeEach
    void setUp() {
        machine = new Machine();
        machine.setId(20L);
        machine.setCode("MC-1");
        machine.setName("Hydraulic Press");
        machine.setStatus(MachineStatus.AVAILABLE);

        User techUser = new User();
        techUser.setId(40L);
        techUser.setUsername("mia");

        technician = new Employee();
        technician.setId(30L);
        technician.setFirstName("Mia");
        technician.setLastName("Tech");
        technician.setUser(techUser);
    }

    private MaintenanceOrder order(MaintenanceStatus status, MaintenanceType type) {
        MaintenanceOrder order = new MaintenanceOrder();
        order.setId(7L);
        order.setOrderNumber("MNT-0001");
        order.setMachine(machine);
        order.setType(type);
        order.setPriority(Priority.MEDIUM);
        order.setStatus(status);
        order.setDescription("Inspect press");
        order.setScheduledDate(LocalDate.now());
        return order;
    }

    private MaintenanceDtos.MaintenanceRequest request(MaintenanceType type, Long assignedToId) {
        return new MaintenanceDtos.MaintenanceRequest(20L, type, Priority.HIGH, assignedToId,
                "Quarterly service", LocalDate.now().plusDays(2), "notes");
    }

    @Test
    void createRejectsMissingMachine() {
        when(machineRepository.findById(20L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(request(MaintenanceType.PREVENTIVE, null)))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(maintenanceRepository, never()).save(any());
    }

    @Test
    void createSchedulesPreventiveOrderAndUpdatesMachine() {
        when(machineRepository.findById(20L)).thenReturn(Optional.of(machine));
        LocalDate scheduled = LocalDate.now().plusDays(5);
        MaintenanceDtos.MaintenanceRequest req = new MaintenanceDtos.MaintenanceRequest(20L,
                MaintenanceType.PREVENTIVE, Priority.MEDIUM, null, "Service", scheduled, null);

        MaintenanceDtos.MaintenanceResponse response = service.create(req);

        assertThat(response.status()).isEqualTo(MaintenanceStatus.SCHEDULED);
        assertThat(response.orderNumber()).startsWith("MNT-");
        assertThat(machine.getNextMaintenanceDate()).isEqualTo(scheduled);
        verify(machineRepository).save(machine);
        verify(auditService).record(eq("MAINTENANCE_CREATE"), eq("MaintenanceOrder"), any(), anyString());
    }

    @Test
    void createNotifiesAssignedTechnician() {
        when(machineRepository.findById(20L)).thenReturn(Optional.of(machine));
        when(employeeRepository.findById(30L)).thenReturn(Optional.of(technician));

        service.create(request(MaintenanceType.CORRECTIVE, 30L));

        verify(notificationService).notifyUser(eq("mia"), eq("Maintenance assigned"), anyString(),
                eq(NotificationType.MAINTENANCE_DUE), eq(NotificationSeverity.INFO), eq("/maintenance"));
    }

    @Test
    void createRejectsMissingAssignee() {
        when(machineRepository.findById(20L)).thenReturn(Optional.of(machine));
        when(employeeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(request(MaintenanceType.CORRECTIVE, 99L)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateRejectsOrderThatIsNotScheduled() {
        when(maintenanceRepository.findById(7L))
                .thenReturn(Optional.of(order(MaintenanceStatus.IN_PROGRESS, MaintenanceType.CORRECTIVE)));

        assertThatThrownBy(() -> service.update(7L, request(MaintenanceType.CORRECTIVE, null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Only scheduled");
    }

    @Test
    void updateAppliesChangesToScheduledOrder() {
        MaintenanceOrder order = order(MaintenanceStatus.SCHEDULED, MaintenanceType.PREVENTIVE);
        when(maintenanceRepository.findById(7L)).thenReturn(Optional.of(order));
        when(machineRepository.findById(20L)).thenReturn(Optional.of(machine));

        MaintenanceDtos.MaintenanceResponse response = service.update(7L,
                new MaintenanceDtos.MaintenanceRequest(20L, MaintenanceType.PREVENTIVE, Priority.URGENT,
                        null, "Updated description", LocalDate.now().plusDays(1), null));

        assertThat(response.description()).isEqualTo("Updated description");
        assertThat(response.priority()).isEqualTo(Priority.URGENT);
        verify(auditService).record(eq("MAINTENANCE_UPDATE"), eq("MaintenanceOrder"), eq("7"), anyString());
    }

    @Test
    void reportBreakdownFlagsMachineWhenDowntimeAlreadyOpen() {
        when(machineRepository.findById(20L)).thenReturn(Optional.of(machine));
        when(downtimeRepository.findFirstByMachineIdAndEndTimeIsNullOrderByStartTimeDesc(20L))
                .thenReturn(Optional.of(new MachineDowntime()));

        MaintenanceDtos.MaintenanceResponse response = service.reportBreakdown(
                new MaintenanceDtos.BreakdownRequest(20L, "Spindle seized", Priority.URGENT, null, null));

        assertThat(response.type()).isEqualTo(MaintenanceType.BREAKDOWN);
        assertThat(response.status()).isEqualTo(MaintenanceStatus.IN_PROGRESS);
        assertThat(response.startedAt()).isNotNull();
        assertThat(machine.getStatus()).isEqualTo(MachineStatus.BREAKDOWN);
        verify(machineRepository).save(machine);
        verify(notificationService).notifyRole(eq(RoleName.MAINTENANCE_ENGINEER), anyString(), anyString(),
                eq(NotificationType.MAINTENANCE_DUE), eq(NotificationSeverity.CRITICAL), eq("/maintenance"));
        verify(notificationService).notifyRole(eq(RoleName.PRODUCTION_MANAGER), anyString(), anyString(),
                eq(NotificationType.MAINTENANCE_DUE), eq(NotificationSeverity.CRITICAL), eq("/machines"));
    }

    @Test
    void reportBreakdownRegistersDowntimeWhenNoneOpen() {
        when(machineRepository.findById(20L)).thenReturn(Optional.of(machine));
        when(downtimeRepository.findFirstByMachineIdAndEndTimeIsNullOrderByStartTimeDesc(20L))
                .thenReturn(Optional.empty());

        service.reportBreakdown(new MaintenanceDtos.BreakdownRequest(20L, "Overheating", Priority.HIGH,
                null, null));

        verify(machineService).reportDowntime(eq(20L), any(MachineDtos.DowntimeRequest.class));
    }

    @Test
    void startRejectsCompletedOrder() {
        when(maintenanceRepository.findById(7L))
                .thenReturn(Optional.of(order(MaintenanceStatus.COMPLETED, MaintenanceType.PREVENTIVE)));

        assertThatThrownBy(() -> service.start(7L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Only scheduled or overdue");
    }

    @Test
    void startMovesOrderAndMachineUnderMaintenance() {
        MaintenanceOrder order = order(MaintenanceStatus.SCHEDULED, MaintenanceType.PREVENTIVE);
        when(maintenanceRepository.findById(7L)).thenReturn(Optional.of(order));
        when(downtimeRepository.findFirstByMachineIdAndEndTimeIsNullOrderByStartTimeDesc(20L))
                .thenReturn(Optional.empty());

        MaintenanceDtos.MaintenanceResponse response = service.start(7L);

        assertThat(response.status()).isEqualTo(MaintenanceStatus.IN_PROGRESS);
        assertThat(response.startedAt()).isNotNull();
        assertThat(machine.getStatus()).isEqualTo(MachineStatus.UNDER_MAINTENANCE);
        verify(machineRepository).save(machine);
        verify(machineService).reportDowntime(eq(20L), any(MachineDtos.DowntimeRequest.class));
        verify(auditService).record(eq("MAINTENANCE_START"), eq("MaintenanceOrder"), eq("7"), anyString());
    }

    @Test
    void completeRejectsOrderThatIsNotInProgress() {
        when(maintenanceRepository.findById(7L))
                .thenReturn(Optional.of(order(MaintenanceStatus.SCHEDULED, MaintenanceType.PREVENTIVE)));

        assertThatThrownBy(() -> service.complete(7L,
                new MaintenanceDtos.CompleteRequest("done", BigDecimal.ZERO, 10L)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Only in-progress");
    }

    @Test
    void completeUsesProvidedDowntimeAndSchedulesNextPreventive() {
        MaintenanceOrder order = order(MaintenanceStatus.IN_PROGRESS, MaintenanceType.PREVENTIVE);
        order.setStartedAt(Instant.now().minusSeconds(600));
        when(maintenanceRepository.findById(7L)).thenReturn(Optional.of(order));
        when(downtimeRepository.findFirstByMachineIdAndEndTimeIsNullOrderByStartTimeDesc(20L))
                .thenReturn(Optional.empty());

        MaintenanceDtos.MaintenanceResponse response = service.complete(7L,
                new MaintenanceDtos.CompleteRequest("Replaced seal", new BigDecimal("250.00"), 45L));

        assertThat(response.status()).isEqualTo(MaintenanceStatus.COMPLETED);
        assertThat(response.completedAt()).isNotNull();
        assertThat(response.downtimeMinutes()).isEqualTo(45L);
        assertThat(response.resolution()).isEqualTo("Replaced seal");
        assertThat(machine.getStatus()).isEqualTo(MachineStatus.AVAILABLE);
        assertThat(machine.getLastMaintenanceDate()).isEqualTo(LocalDate.now());
        assertThat(machine.getNextMaintenanceDate()).isEqualTo(LocalDate.now().plusMonths(3));
        verify(machineRepository).save(machine);
    }

    @Test
    void cancelRejectsCompletedOrder() {
        when(maintenanceRepository.findById(7L))
                .thenReturn(Optional.of(order(MaintenanceStatus.COMPLETED, MaintenanceType.CORRECTIVE)));

        assertThatThrownBy(() -> service.cancel(7L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Completed maintenance orders cannot be cancelled");
    }

    @Test
    void cancelMarksOrderCancelled() {
        when(maintenanceRepository.findById(7L))
                .thenReturn(Optional.of(order(MaintenanceStatus.SCHEDULED, MaintenanceType.CORRECTIVE)));

        MaintenanceDtos.MaintenanceResponse response = service.cancel(7L);

        assertThat(response.status()).isEqualTo(MaintenanceStatus.CANCELLED);
        verify(maintenanceRepository).save(any(MaintenanceOrder.class));
    }

    @Test
    void deleteRejectsInProgressOrder() {
        when(maintenanceRepository.findById(7L))
                .thenReturn(Optional.of(order(MaintenanceStatus.IN_PROGRESS, MaintenanceType.CORRECTIVE)));

        assertThatThrownBy(() -> service.delete(7L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("In-progress maintenance orders cannot be deleted");
        verify(maintenanceRepository, never()).delete(any());
    }

    @Test
    void markOverdueFlagsOrdersAndNotifiesEngineers() {
        MaintenanceOrder first = order(MaintenanceStatus.SCHEDULED, MaintenanceType.PREVENTIVE);
        MaintenanceOrder second = order(MaintenanceStatus.SCHEDULED, MaintenanceType.PREVENTIVE);
        when(maintenanceRepository.findByScheduledDateLessThanEqualAndStatusIn(any(LocalDate.class), anyList()))
                .thenReturn(List.of(first, second));

        int updated = service.markOverdue();

        assertThat(updated).isEqualTo(2);
        assertThat(first.getStatus()).isEqualTo(MaintenanceStatus.OVERDUE);
        assertThat(second.getStatus()).isEqualTo(MaintenanceStatus.OVERDUE);
        verify(notificationService, times(2)).notifyRole(eq(RoleName.MAINTENANCE_ENGINEER), anyString(),
                anyString(), eq(NotificationType.MAINTENANCE_DUE), eq(NotificationSeverity.WARNING),
                eq("/maintenance"));
    }

    @Test
    void summaryAggregatesStatusCounts() {
        when(maintenanceRepository.countByStatus(MaintenanceStatus.SCHEDULED)).thenReturn(4L);
        when(maintenanceRepository.countByStatus(MaintenanceStatus.IN_PROGRESS)).thenReturn(2L);
        when(maintenanceRepository.countByStatus(MaintenanceStatus.COMPLETED)).thenReturn(10L);
        when(maintenanceRepository.countByStatus(MaintenanceStatus.OVERDUE)).thenReturn(1L);
        when(maintenanceRepository.countByStatusIn(anyList())).thenReturn(7L);

        MaintenanceDtos.MaintenanceSummary summary = service.summary();

        assertThat(summary.scheduled()).isEqualTo(4L);
        assertThat(summary.inProgress()).isEqualTo(2L);
        assertThat(summary.completed()).isEqualTo(10L);
        assertThat(summary.overdue()).isEqualTo(1L);
        assertThat(summary.breakdowns()).isEqualTo(7L);
    }

    @Test
    void getMissingOrderThrowsNotFound() {
        when(maintenanceRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
