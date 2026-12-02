package com.factorypulse.machines.service;

import com.factorypulse.audit.service.AuditService;
import com.factorypulse.common.dto.PageResponse;
import com.factorypulse.common.enums.DowntimeCategory;
import com.factorypulse.common.enums.MachineStatus;
import com.factorypulse.common.exception.BusinessException;
import com.factorypulse.common.exception.ResourceNotFoundException;
import com.factorypulse.employees.repository.EmployeeRepository;
import com.factorypulse.machines.dto.MachineDtos;
import com.factorypulse.machines.entity.Machine;
import com.factorypulse.machines.entity.MachineDowntime;
import com.factorypulse.machines.repository.MachineDowntimeRepository;
import com.factorypulse.machines.repository.MachineRepository;
import com.factorypulse.productionlines.repository.ProductionLineRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
public class MachineServiceImpl implements MachineService {

    private final MachineRepository machineRepository;
    private final MachineDowntimeRepository downtimeRepository;
    private final ProductionLineRepository lineRepository;
    private final EmployeeRepository employeeRepository;
    private final AuditService auditService;

    public MachineServiceImpl(MachineRepository machineRepository, MachineDowntimeRepository downtimeRepository,
                              ProductionLineRepository lineRepository, EmployeeRepository employeeRepository,
                              AuditService auditService) {
        this.machineRepository = machineRepository;
        this.downtimeRepository = downtimeRepository;
        this.lineRepository = lineRepository;
        this.employeeRepository = employeeRepository;
        this.auditService = auditService;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<MachineDtos.MachineResponse> search(String search, Long lineId, MachineStatus status,
                                                            Pageable pageable) {
        Page<Machine> page = machineRepository.filter(search == null ? "" : search.trim(), lineId, status, pageable);
        return PageResponse.from(page, MachineDtos.MachineResponse::from);
    }

    @Override
    @Transactional(readOnly = true)
    public MachineDtos.MachineResponse get(Long id) {
        return MachineDtos.MachineResponse.from(find(id));
    }

    @Override
    @Transactional
    public MachineDtos.MachineResponse create(MachineDtos.MachineRequest request) {
        if (machineRepository.existsByCodeIgnoreCase(request.code())) {
            throw new BusinessException("Machine code already exists");
        }
        if (machineRepository.existsBySerialNumberIgnoreCase(request.serialNumber())) {
            throw new BusinessException("Machine serial number already exists");
        }
        Machine machine = new Machine();
        apply(machine, request);
        machineRepository.save(machine);
        auditService.record("MACHINE_CREATE", "Machine", String.valueOf(machine.getId()),
                "Registered machine " + machine.getCode());
        return MachineDtos.MachineResponse.from(machine);
    }

    @Override
    @Transactional
    public MachineDtos.MachineResponse update(Long id, MachineDtos.MachineRequest request) {
        Machine machine = find(id);
        if (!machine.getCode().equalsIgnoreCase(request.code()) && machineRepository.existsByCodeIgnoreCase(request.code())) {
            throw new BusinessException("Machine code already exists");
        }
        if (!machine.getSerialNumber().equalsIgnoreCase(request.serialNumber())
                && machineRepository.existsBySerialNumberIgnoreCase(request.serialNumber())) {
            throw new BusinessException("Machine serial number already exists");
        }
        apply(machine, request);
        machineRepository.save(machine);
        auditService.record("MACHINE_UPDATE", "Machine", String.valueOf(id), "Updated machine " + machine.getCode());
        return MachineDtos.MachineResponse.from(machine);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Machine machine = find(id);
        machine.setStatus(MachineStatus.OFFLINE);
        machineRepository.save(machine);
        auditService.record("MACHINE_OFFLINE", "Machine", String.valueOf(id), "Set machine offline " + machine.getCode());
    }

    @Override
    @Transactional
    public MachineDtos.MachineResponse changeStatus(Long id, MachineDtos.MachineStatusRequest request) {
        Machine machine = find(id);
        if (request.status() == MachineStatus.BREAKDOWN && downtimeRepository
                .findFirstByMachineIdAndEndTimeIsNullOrderByStartTimeDesc(id).isEmpty()) {
            throw new BusinessException("Record a downtime event before marking a machine as broken down");
        }
        machine.setStatus(request.status());
        machineRepository.save(machine);
        auditService.record("MACHINE_STATUS", "Machine", String.valueOf(id),
                "Changed machine " + machine.getCode() + " status to " + request.status());
        return MachineDtos.MachineResponse.from(machine);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MachineDtos.DowntimeResponse> downtime(Long machineId) {
        find(machineId);
        return downtimeRepository.findByMachineIdOrderByStartTimeDesc(machineId).stream()
                .map(MachineDtos.DowntimeResponse::from).toList();
    }

    @Override
    @Transactional
    public MachineDtos.DowntimeResponse reportDowntime(Long machineId, MachineDtos.DowntimeRequest request) {
        Machine machine = find(machineId);
        downtimeRepository.findFirstByMachineIdAndEndTimeIsNullOrderByStartTimeDesc(machineId)
                .ifPresent(open -> {
                    throw new BusinessException("Machine already has an open downtime event");
                });
        MachineDowntime downtime = new MachineDowntime();
        downtime.setMachine(machine);
        downtime.setReason(request.reason());
        downtime.setCategory(request.category());
        downtime.setStartTime(request.startTime() == null ? Instant.now() : request.startTime());
        downtime.setReportedBy(request.reportedByEmployeeId() == null ? null
                : employeeRepository.findById(request.reportedByEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee", request.reportedByEmployeeId())));
        downtime.setNotes(request.notes());
        downtimeRepository.save(downtime);
        machine.setStatus(request.category() == DowntimeCategory.MAINTENANCE
                ? MachineStatus.UNDER_MAINTENANCE : MachineStatus.BREAKDOWN);
        machineRepository.save(machine);
        auditService.record("MACHINE_DOWNTIME_START", "Machine", String.valueOf(machineId),
                "Downtime started: " + request.reason());
        return MachineDtos.DowntimeResponse.from(downtime);
    }

    @Override
    @Transactional
    public MachineDtos.DowntimeResponse endDowntime(Long downtimeId) {
        MachineDowntime downtime = downtimeRepository.findById(downtimeId)
                .orElseThrow(() -> new ResourceNotFoundException("Downtime", downtimeId));
        if (downtime.getEndTime() != null) {
            throw new BusinessException("Downtime event is already closed");
        }
        Instant end = Instant.now();
        downtime.setEndTime(end);
        downtime.setDurationMinutes(Math.max(1, Duration.between(downtime.getStartTime(), end).toMinutes()));
        downtimeRepository.save(downtime);
        Machine machine = downtime.getMachine();
        if (machine.getStatus() == MachineStatus.BREAKDOWN
                || machine.getStatus() == MachineStatus.UNDER_MAINTENANCE) {
            machine.setStatus(MachineStatus.AVAILABLE);
            machineRepository.save(machine);
        }
        auditService.record("MACHINE_DOWNTIME_END", "Machine", String.valueOf(machine.getId()),
                "Downtime ended: " + downtime.getReason());
        return MachineDtos.DowntimeResponse.from(downtime);
    }

    @Override
    @Transactional(readOnly = true)
    public long downtimeMinutes(Long machineId, Instant from, Instant to) {
        return downtimeRepository.findByMachineIdOrderByStartTimeDesc(machineId).stream()
                .filter(d -> d.getEndTime() != null && d.getStartTime().isBefore(to)
                        && d.getEndTime().isAfter(from))
                .mapToLong(d -> d.getDurationMinutes() == null ? 0 : d.getDurationMinutes()).sum();
    }

    private void apply(Machine machine, MachineDtos.MachineRequest request) {
        machine.setCode(request.code().trim());
        machine.setName(request.name().trim());
        machine.setType(request.type().trim());
        machine.setManufacturer(request.manufacturer());
        machine.setModel(request.model());
        machine.setSerialNumber(request.serialNumber().trim());
        machine.setProductionLine(request.lineId() == null ? null : lineRepository.findById(request.lineId())
                .orElseThrow(() -> new ResourceNotFoundException("Production line", request.lineId())));
        machine.setCapacityPerHour(request.capacityPerHour());
        machine.setStatus(request.status());
        machine.setAvailabilityTarget(request.availabilityTarget() == null
                ? java.math.BigDecimal.valueOf(95) : request.availabilityTarget());
        machine.setCommissionedDate(request.commissionedDate());
        machine.setLastMaintenanceDate(request.lastMaintenanceDate());
        machine.setNextMaintenanceDate(request.nextMaintenanceDate());
        machine.setNotes(request.notes());
    }

    private Machine find(Long id) {
        return machineRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Machine", id));
    }
}
