package com.factorypulse.productionlines.service;

import com.factorypulse.audit.service.AuditService;
import com.factorypulse.common.dto.PageResponse;
import com.factorypulse.common.enums.ProductionSource;
import com.factorypulse.common.enums.WorkOrderStatus;
import com.factorypulse.common.exception.ResourceNotFoundException;
import com.factorypulse.employees.repository.EmployeeRepository;
import com.factorypulse.machines.repository.MachineRepository;
import com.factorypulse.productionlines.dto.LineDtos;
import com.factorypulse.productionlines.entity.ProductionLine;
import com.factorypulse.productionlines.entity.ProductionLog;
import com.factorypulse.productionlines.repository.ProductionLineRepository;
import com.factorypulse.productionlines.repository.ProductionLogRepository;
import com.factorypulse.shifts.entity.Shift;
import com.factorypulse.shifts.repository.ShiftRepository;
import com.factorypulse.workorders.entity.WorkOrder;
import com.factorypulse.workorders.repository.WorkOrderRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Service
public class ProductionLineServiceImpl implements ProductionLineService {

    private final ProductionLineRepository lineRepository;
    private final ProductionLogRepository logRepository;
    private final MachineRepository machineRepository;
    private final WorkOrderRepository workOrderRepository;
    private final ShiftRepository shiftRepository;
    private final EmployeeRepository employeeRepository;
    private final AuditService auditService;

    public ProductionLineServiceImpl(ProductionLineRepository lineRepository, ProductionLogRepository logRepository,
                                     MachineRepository machineRepository, WorkOrderRepository workOrderRepository,
                                     ShiftRepository shiftRepository, EmployeeRepository employeeRepository,
                                     AuditService auditService) {
        this.lineRepository = lineRepository;
        this.logRepository = logRepository;
        this.machineRepository = machineRepository;
        this.workOrderRepository = workOrderRepository;
        this.shiftRepository = shiftRepository;
        this.employeeRepository = employeeRepository;
        this.auditService = auditService;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<LineDtos.LineResponse> search(String search, Pageable pageable) {
        Page<ProductionLine> page = lineRepository.search(search == null ? "" : search.trim(), pageable);
        return PageResponse.from(page, LineDtos.LineResponse::from);
    }

    @Override
    @Transactional(readOnly = true)
    public LineDtos.LineResponse get(Long id) {
        return LineDtos.LineResponse.from(find(id));
    }

    @Override
    @Transactional
    public LineDtos.LineResponse create(LineDtos.LineRequest request) {
        if (lineRepository.existsByCodeIgnoreCase(request.code())) {
            throw new com.factorypulse.common.exception.BusinessException("Production line code already exists");
        }
        ProductionLine line = new ProductionLine();
        apply(line, request);
        lineRepository.save(line);
        auditService.record("LINE_CREATE", "ProductionLine", String.valueOf(line.getId()),
                "Created production line " + line.getCode());
        return LineDtos.LineResponse.from(line);
    }

    @Override
    @Transactional
    public LineDtos.LineResponse update(Long id, LineDtos.LineRequest request) {
        ProductionLine line = find(id);
        if (!line.getCode().equalsIgnoreCase(request.code()) && lineRepository.existsByCodeIgnoreCase(request.code())) {
            throw new com.factorypulse.common.exception.BusinessException("Production line code already exists");
        }
        apply(line, request);
        lineRepository.save(line);
        auditService.record("LINE_UPDATE", "ProductionLine", String.valueOf(id),
                "Updated production line " + line.getCode());
        return LineDtos.LineResponse.from(line);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        ProductionLine line = find(id);
        line.setStatus(com.factorypulse.common.enums.LineStatus.STOPPED);
        lineRepository.save(line);
        auditService.record("LINE_STOP", "ProductionLine", String.valueOf(id),
                "Stopped production line " + line.getCode());
    }

    @Override
    @Transactional(readOnly = true)
    public LineDtos.LiveLineResponse live(Long id) {
        ProductionLine line = find(id);
        LocalDate today = LocalDate.now();
        List<ProductionLog> logs = logRepository.findByProductionLineIdAndProductionDateOrderByRecordedAtDesc(id, today);
        BigDecimal produced = logs.stream().map(ProductionLog::getQuantityProduced)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal rejected = logs.stream().map(ProductionLog::getQuantityRejected)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        Shift shift = currentShift();
        BigDecimal hours = BigDecimal.valueOf(shift == null ? 8 : Math.max(1, elapsedHours(shift)));
        BigDecimal speed = produced.divide(hours, 2, RoundingMode.HALF_UP);
        List<LineDtos.MachineStatusView> machines = machineRepository.findByProductionLineId(id).stream()
                .map(m -> new LineDtos.MachineStatusView(m.getId(), m.getCode(), m.getName(), m.getStatus()))
                .toList();
        List<LineDtos.ActiveOrderView> orders = workOrderRepository
                .findByProductionLineIdAndStatus(id, WorkOrderStatus.IN_PROGRESS).stream()
                .map(this::activeOrder).toList();
        boolean simulated = logs.stream().anyMatch(l -> l.getSource() == ProductionSource.SIMULATED);
        return new LineDtos.LiveLineResponse(line.getId(), line.getCode(), line.getName(), line.getStatus(),
                line.getCapacityPerHour(), produced, rejected, speed, shift == null ? null : shift.getName(),
                machines, orders, simulated, Instant.now());
    }

    @Override
    @Transactional(readOnly = true)
    public List<LineDtos.LiveLineResponse> allLive() {
        return lineRepository.findAll().stream().map(line -> live(line.getId())).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<LineDtos.ProductionLogResponse> logs(Long lineId, LocalDate date) {
        find(lineId);
        return logRepository.findByProductionLineIdAndProductionDateOrderByRecordedAtDesc(
                        lineId, date == null ? LocalDate.now() : date).stream()
                .map(LineDtos.ProductionLogResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<LineDtos.ProductionLogResponse> recentLogs() {
        return logRepository.findTop20ByOrderByRecordedAtDesc().stream()
                .map(LineDtos.ProductionLogResponse::from).toList();
    }

    private LineDtos.ActiveOrderView activeOrder(WorkOrder order) {
        return new LineDtos.ActiveOrderView(order.getId(), order.getOrderNumber(), order.getProduct().getName(),
                order.getPlannedQuantity(), order.getCompletedQuantity(), order.getCompletionPercentage(),
                order.getStatus(), order.getPriority().name());
    }

    private Shift currentShift() {
        LocalTime now = LocalTime.now();
        return shiftRepository.findByActiveTrueOrderByStartTimeAsc().stream()
                .filter(shift -> {
                    LocalTime start = shift.getStartTime();
                    LocalTime end = shift.getEndTime();
                    if (end.isAfter(start)) {
                        return !now.isBefore(start) && now.isBefore(end);
                    }
                    return !now.isBefore(start) || now.isBefore(end);
                }).findFirst().orElse(null);
    }

    private long elapsedHours(Shift shift) {
        LocalTime now = LocalTime.now();
        LocalTime start = shift.getStartTime();
        long minutes = Duration.between(start, now).toMinutes();
        if (minutes < 0) {
            minutes += Duration.ofDays(1).toMinutes();
        }
        return Math.max(1, (minutes + 59) / 60);
    }

    private void apply(ProductionLine line, LineDtos.LineRequest request) {
        line.setCode(request.code().trim());
        line.setName(request.name().trim());
        line.setLocation(request.location());
        line.setCapacityPerHour(request.capacityPerHour());
        line.setStatus(request.status());
        line.setSupervisor(request.supervisorId() == null ? null : employeeRepository.findById(request.supervisorId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee", request.supervisorId())));
        line.setDescription(request.description());
    }

    private ProductionLine find(Long id) {
        return lineRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Production line", id));
    }
}
