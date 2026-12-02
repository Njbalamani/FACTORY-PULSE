package com.factorypulse.maintenance.service;

import com.factorypulse.audit.service.AuditService;
import com.factorypulse.common.dto.PageResponse;
import com.factorypulse.common.enums.DowntimeCategory;
import com.factorypulse.common.enums.MachineStatus;
import com.factorypulse.common.enums.MaintenanceStatus;
import com.factorypulse.common.enums.MaintenanceType;
import com.factorypulse.common.enums.NotificationSeverity;
import com.factorypulse.common.enums.NotificationType;
import com.factorypulse.common.enums.RoleName;
import com.factorypulse.common.exception.BusinessException;
import com.factorypulse.common.exception.ResourceNotFoundException;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
public class MaintenanceServiceImpl implements MaintenanceService {

    private final MaintenanceOrderRepository maintenanceRepository;
    private final MachineRepository machineRepository;
    private final MachineDowntimeRepository downtimeRepository;
    private final MachineService machineService;
    private final EmployeeRepository employeeRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public MaintenanceServiceImpl(MaintenanceOrderRepository maintenanceRepository, MachineRepository machineRepository,
                                  MachineDowntimeRepository downtimeRepository, MachineService machineService,
                                  EmployeeRepository employeeRepository, NotificationService notificationService,
                                  AuditService auditService) {
        this.maintenanceRepository = maintenanceRepository;
        this.machineRepository = machineRepository;
        this.downtimeRepository = downtimeRepository;
        this.machineService = machineService;
        this.employeeRepository = employeeRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<MaintenanceDtos.MaintenanceResponse> search(String search, MaintenanceStatus status,
                                                                    Long machineId, MaintenanceType type,
                                                                    Pageable pageable) {
        Page<MaintenanceOrder> page = maintenanceRepository.filter(search == null ? "" : search.trim(), status,
                machineId, type, pageable);
        return PageResponse.from(page, MaintenanceDtos.MaintenanceResponse::from);
    }

    @Override
    @Transactional(readOnly = true)
    public MaintenanceDtos.MaintenanceResponse get(Long id) {
        return MaintenanceDtos.MaintenanceResponse.from(find(id));
    }

    @Override
    @Transactional
    public MaintenanceDtos.MaintenanceResponse create(MaintenanceDtos.MaintenanceRequest request) {
        Machine machine = findMachine(request.machineId());
        MaintenanceOrder order = new MaintenanceOrder();
        order.setOrderNumber(generateNumber("MNT"));
        order.setMachine(machine);
        order.setType(request.type());
        order.setPriority(request.priority());
        order.setStatus(MaintenanceStatus.SCHEDULED);
        order.setAssignedTo(request.assignedToId() == null ? null
                : employeeRepository.findById(request.assignedToId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee", request.assignedToId())));
        order.setDescription(request.description());
        order.setScheduledDate(request.scheduledDate());
        order.setNotes(request.notes());
        maintenanceRepository.save(order);
        if (request.type() == MaintenanceType.PREVENTIVE) {
            machine.setNextMaintenanceDate(request.scheduledDate());
            machineRepository.save(machine);
        }
        if (order.getAssignedTo() != null && order.getAssignedTo().getUser() != null) {
            notificationService.notifyUser(order.getAssignedTo().getUser().getUsername(),
                    "Maintenance assigned", "You were assigned " + order.getType() + " maintenance for "
                            + machine.getName() + " on " + order.getScheduledDate(),
                    NotificationType.MAINTENANCE_DUE, NotificationSeverity.INFO, "/maintenance");
        }
        auditService.record("MAINTENANCE_CREATE", "MaintenanceOrder", String.valueOf(order.getId()),
                "Created maintenance order " + order.getOrderNumber());
        return MaintenanceDtos.MaintenanceResponse.from(order);
    }

    @Override
    @Transactional
    public MaintenanceDtos.MaintenanceResponse update(Long id, MaintenanceDtos.MaintenanceRequest request) {
        MaintenanceOrder order = find(id);
        if (order.getStatus() != MaintenanceStatus.SCHEDULED) {
            throw new BusinessException("Only scheduled maintenance orders can be edited");
        }
        order.setMachine(findMachine(request.machineId()));
        order.setType(request.type());
        order.setPriority(request.priority());
        order.setAssignedTo(request.assignedToId() == null ? null
                : employeeRepository.findById(request.assignedToId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee", request.assignedToId())));
        order.setDescription(request.description());
        order.setScheduledDate(request.scheduledDate());
        order.setNotes(request.notes());
        maintenanceRepository.save(order);
        auditService.record("MAINTENANCE_UPDATE", "MaintenanceOrder", String.valueOf(id),
                "Updated maintenance order " + order.getOrderNumber());
        return MaintenanceDtos.MaintenanceResponse.from(order);
    }

    @Override
    @Transactional
    public MaintenanceDtos.MaintenanceResponse reportBreakdown(MaintenanceDtos.BreakdownRequest request) {
        Machine machine = findMachine(request.machineId());
        MaintenanceOrder order = new MaintenanceOrder();
        order.setOrderNumber(generateNumber("BRK"));
        order.setMachine(machine);
        order.setType(MaintenanceType.BREAKDOWN);
        order.setPriority(request.priority());
        order.setStatus(MaintenanceStatus.IN_PROGRESS);
        order.setAssignedTo(request.assignedToId() == null ? null
                : employeeRepository.findById(request.assignedToId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee", request.assignedToId())));
        order.setDescription(request.description());
        order.setScheduledDate(LocalDate.now());
        order.setStartedAt(Instant.now());
        order.setNotes(request.notes());
        maintenanceRepository.save(order);
        if (downtimeRepository.findFirstByMachineIdAndEndTimeIsNullOrderByStartTimeDesc(machine.getId()).isEmpty()) {
            machineService.reportDowntime(machine.getId(), new MachineDtos.DowntimeRequest(
                    request.description(), DowntimeCategory.UNPLANNED, Instant.now(),
                    request.assignedToId(), "Breakdown maintenance order " + order.getOrderNumber()));
        } else {
            machine.setStatus(MachineStatus.BREAKDOWN);
            machineRepository.save(machine);
        }
        String message = "Breakdown reported for " + machine.getName() + " (" + machine.getCode() + "): "
                + request.description();
        notificationService.notifyRole(RoleName.MAINTENANCE_ENGINEER, "Machine breakdown", message,
                NotificationType.MAINTENANCE_DUE, NotificationSeverity.CRITICAL, "/maintenance");
        notificationService.notifyRole(RoleName.PRODUCTION_MANAGER, "Machine breakdown", message,
                NotificationType.MAINTENANCE_DUE, NotificationSeverity.CRITICAL, "/machines");
        auditService.record("MAINTENANCE_BREAKDOWN", "MaintenanceOrder", String.valueOf(order.getId()),
                "Reported breakdown for machine " + machine.getCode());
        return MaintenanceDtos.MaintenanceResponse.from(order);
    }

    @Override
    @Transactional
    public MaintenanceDtos.MaintenanceResponse start(Long id) {
        MaintenanceOrder order = find(id);
        if (order.getStatus() != MaintenanceStatus.SCHEDULED && order.getStatus() != MaintenanceStatus.OVERDUE) {
            throw new BusinessException("Only scheduled or overdue maintenance orders can be started");
        }
        order.setStatus(MaintenanceStatus.IN_PROGRESS);
        order.setStartedAt(Instant.now());
        maintenanceRepository.save(order);
        Machine machine = order.getMachine();
        machine.setStatus(MachineStatus.UNDER_MAINTENANCE);
        machineRepository.save(machine);
        if (downtimeRepository.findFirstByMachineIdAndEndTimeIsNullOrderByStartTimeDesc(machine.getId()).isEmpty()) {
            machineService.reportDowntime(machine.getId(), new MachineDtos.DowntimeRequest(
                    "Maintenance: " + order.getDescription(), DowntimeCategory.MAINTENANCE, Instant.now(),
                    order.getAssignedTo() == null ? null : order.getAssignedTo().getId(),
                    "Maintenance order " + order.getOrderNumber()));
        }
        auditService.record("MAINTENANCE_START", "MaintenanceOrder", String.valueOf(id),
                "Started maintenance order " + order.getOrderNumber());
        return MaintenanceDtos.MaintenanceResponse.from(order);
    }

    @Override
    @Transactional
    public MaintenanceDtos.MaintenanceResponse complete(Long id, MaintenanceDtos.CompleteRequest request) {
        MaintenanceOrder order = find(id);
        if (order.getStatus() != MaintenanceStatus.IN_PROGRESS) {
            throw new BusinessException("Only in-progress maintenance orders can be completed");
        }
        order.setStatus(MaintenanceStatus.COMPLETED);
        order.setCompletedAt(Instant.now());
        order.setResolution(request.resolution());
        order.setCost(request.cost());
        Machine machine = order.getMachine();
        MachineDowntime open = downtimeRepository
                .findFirstByMachineIdAndEndTimeIsNullOrderByStartTimeDesc(machine.getId()).orElse(null);
        if (open != null) {
            MachineDtos.DowntimeResponse closed = machineService.endDowntime(open.getId());
            order.setDowntimeMinutes(closed.durationMinutes());
        } else if (request.downtimeMinutes() != null) {
            order.setDowntimeMinutes(request.downtimeMinutes());
        } else if (order.getStartedAt() != null) {
            order.setDowntimeMinutes(Math.max(1, Duration.between(order.getStartedAt(), Instant.now()).toMinutes()));
        }
        maintenanceRepository.save(order);
        machine.setStatus(MachineStatus.AVAILABLE);
        machine.setLastMaintenanceDate(LocalDate.now());
        if (order.getType() == MaintenanceType.PREVENTIVE) {
            machine.setNextMaintenanceDate(LocalDate.now().plusMonths(3));
        }
        machineRepository.save(machine);
        auditService.record("MAINTENANCE_COMPLETE", "MaintenanceOrder", String.valueOf(id),
                "Completed maintenance order " + order.getOrderNumber());
        return MaintenanceDtos.MaintenanceResponse.from(order);
    }

    @Override
    @Transactional
    public MaintenanceDtos.MaintenanceResponse cancel(Long id) {
        MaintenanceOrder order = find(id);
        if (order.getStatus() == MaintenanceStatus.COMPLETED) {
            throw new BusinessException("Completed maintenance orders cannot be cancelled");
        }
        order.setStatus(MaintenanceStatus.CANCELLED);
        maintenanceRepository.save(order);
        auditService.record("MAINTENANCE_CANCEL", "MaintenanceOrder", String.valueOf(id),
                "Cancelled maintenance order " + order.getOrderNumber());
        return MaintenanceDtos.MaintenanceResponse.from(order);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        MaintenanceOrder order = find(id);
        if (order.getStatus() == MaintenanceStatus.IN_PROGRESS) {
            throw new BusinessException("In-progress maintenance orders cannot be deleted");
        }
        maintenanceRepository.delete(order);
        auditService.record("MAINTENANCE_DELETE", "MaintenanceOrder", String.valueOf(id),
                "Deleted maintenance order " + order.getOrderNumber());
    }

    @Override
    @Transactional(readOnly = true)
    public List<MaintenanceDtos.MaintenanceResponse> machineHistory(Long machineId) {
        findMachine(machineId);
        return maintenanceRepository.findByMachineIdOrderByScheduledDateDesc(machineId).stream()
                .map(MaintenanceDtos.MaintenanceResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public MaintenanceDtos.MaintenanceSummary summary() {
        long scheduled = maintenanceRepository.countByStatus(MaintenanceStatus.SCHEDULED);
        long inProgress = maintenanceRepository.countByStatus(MaintenanceStatus.IN_PROGRESS);
        long completed = maintenanceRepository.countByStatus(MaintenanceStatus.COMPLETED);
        long overdue = maintenanceRepository.countByStatus(MaintenanceStatus.OVERDUE);
        long breakdowns = maintenanceRepository.countByStatusIn(List.of(MaintenanceStatus.SCHEDULED,
                MaintenanceStatus.IN_PROGRESS, MaintenanceStatus.OVERDUE));
        return new MaintenanceDtos.MaintenanceSummary(scheduled, inProgress, completed, overdue, breakdowns);
    }

    @Override
    @Transactional
    public int markOverdue() {
        List<MaintenanceOrder> overdue = maintenanceRepository
                .findByScheduledDateLessThanEqualAndStatusIn(LocalDate.now(),
                        List.of(MaintenanceStatus.SCHEDULED));
        for (MaintenanceOrder order : overdue) {
            order.setStatus(MaintenanceStatus.OVERDUE);
            maintenanceRepository.save(order);
            notificationService.notifyRole(RoleName.MAINTENANCE_ENGINEER, "Maintenance overdue",
                    "Maintenance order " + order.getOrderNumber() + " for " + order.getMachine().getName()
                            + " is overdue.", NotificationType.MAINTENANCE_DUE, NotificationSeverity.WARNING,
                    "/maintenance");
        }
        return overdue.size();
    }

    private MaintenanceOrder find(Long id) {
        return maintenanceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Maintenance order", id));
    }

    private Machine findMachine(Long id) {
        return machineRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Machine", id));
    }

    private String generateNumber(String prefix) {
        return prefix + "-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-"
                + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }
}
