package com.factorypulse.workorders.service;

import com.factorypulse.audit.service.AuditService;
import com.factorypulse.common.dto.PageResponse;
import com.factorypulse.common.enums.LineStatus;
import com.factorypulse.common.enums.NotificationSeverity;
import com.factorypulse.common.enums.NotificationType;
import com.factorypulse.common.enums.Priority;
import com.factorypulse.common.enums.ProductionSource;
import com.factorypulse.common.enums.RoleName;
import com.factorypulse.common.enums.ScheduleStatus;
import com.factorypulse.common.enums.WorkOrderStatus;
import com.factorypulse.common.exception.BusinessException;
import com.factorypulse.common.exception.ResourceNotFoundException;
import com.factorypulse.employees.repository.EmployeeRepository;
import com.factorypulse.inventory.service.InventoryService;
import com.factorypulse.machines.repository.MachineRepository;
import com.factorypulse.materials.entity.RawMaterial;
import com.factorypulse.materials.repository.RawMaterialRepository;
import com.factorypulse.notifications.service.NotificationService;
import com.factorypulse.production.entity.Product;
import com.factorypulse.production.entity.ProductionPlan;
import com.factorypulse.production.repository.ProductRepository;
import com.factorypulse.production.repository.ProductionPlanRepository;
import com.factorypulse.production.service.ProductionService;
import com.factorypulse.productionlines.entity.ProductionLine;
import com.factorypulse.productionlines.entity.ProductionLog;
import com.factorypulse.productionlines.repository.ProductionLineRepository;
import com.factorypulse.productionlines.repository.ProductionLogRepository;
import com.factorypulse.shifts.entity.Shift;
import com.factorypulse.shifts.repository.ShiftRepository;
import com.factorypulse.workorders.dto.WorkOrderDtos;
import com.factorypulse.workorders.entity.WorkOrder;
import com.factorypulse.workorders.entity.WorkOrderMaterial;
import com.factorypulse.workorders.repository.WorkOrderMaterialRepository;
import com.factorypulse.workorders.repository.WorkOrderRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class WorkOrderServiceImpl implements WorkOrderService {

    private final WorkOrderRepository workOrderRepository;
    private final WorkOrderMaterialRepository materialRepository;
    private final ProductRepository productRepository;
    private final ProductionPlanRepository planRepository;
    private final ProductionLineRepository lineRepository;
    private final EmployeeRepository employeeRepository;
    private final RawMaterialRepository rawMaterialRepository;
    private final MachineRepository machineRepository;
    private final ShiftRepository shiftRepository;
    private final ProductionLogRepository productionLogRepository;
    private final ProductionService productionService;
    private final InventoryService inventoryService;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final SimpMessagingTemplate messagingTemplate;

    public WorkOrderServiceImpl(WorkOrderRepository workOrderRepository,
                                WorkOrderMaterialRepository materialRepository,
                                ProductRepository productRepository, ProductionPlanRepository planRepository,
                                ProductionLineRepository lineRepository, EmployeeRepository employeeRepository,
                                RawMaterialRepository rawMaterialRepository, MachineRepository machineRepository,
                                ShiftRepository shiftRepository, ProductionLogRepository productionLogRepository,
                                ProductionService productionService, InventoryService inventoryService,
                                NotificationService notificationService, AuditService auditService,
                                SimpMessagingTemplate messagingTemplate) {
        this.workOrderRepository = workOrderRepository;
        this.materialRepository = materialRepository;
        this.productRepository = productRepository;
        this.planRepository = planRepository;
        this.lineRepository = lineRepository;
        this.employeeRepository = employeeRepository;
        this.rawMaterialRepository = rawMaterialRepository;
        this.machineRepository = machineRepository;
        this.shiftRepository = shiftRepository;
        this.productionLogRepository = productionLogRepository;
        this.productionService = productionService;
        this.inventoryService = inventoryService;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.messagingTemplate = messagingTemplate;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<WorkOrderDtos.WorkOrderResponse> search(String search, WorkOrderStatus status, Long lineId,
                                                                Priority priority, LocalDate from, LocalDate to,
                                                                Pageable pageable) {
        Page<WorkOrder> page = workOrderRepository.filter(search == null ? "" : search.trim(), status, lineId,
                priority, from, to, pageable);
        return PageResponse.from(page, this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public WorkOrderDtos.WorkOrderResponse get(Long id) {
        return toResponse(find(id));
    }

    @Override
    @Transactional
    public WorkOrderDtos.WorkOrderResponse create(WorkOrderDtos.CreateRequest request) {
        if (request.plannedEnd().isBefore(request.plannedStart())) {
            throw new BusinessException("Planned end date cannot be before planned start date");
        }
        WorkOrder order = new WorkOrder();
        order.setOrderNumber(request.orderNumber() == null || request.orderNumber().isBlank()
                ? generateOrderNumber() : request.orderNumber().trim());
        if (workOrderRepository.existsByOrderNumberIgnoreCase(order.getOrderNumber())) {
            throw new BusinessException("Work order number already exists");
        }
        apply(order, request);
        order.setStatus(WorkOrderStatus.DRAFT);
        if (request.materials() != null) {
            Set<Long> seen = new HashSet<>();
            for (WorkOrderDtos.MaterialRequest materialRequest : request.materials()) {
                if (!seen.add(materialRequest.materialId())) {
                    throw new BusinessException("Duplicate material in work order: " + materialRequest.materialId());
                }
                order.getMaterials().add(buildMaterial(order, materialRequest.materialId(),
                        materialRequest.requiredQuantity(),
                        materialRequest.allocatedQuantity() == null
                                ? BigDecimal.ZERO : materialRequest.allocatedQuantity()));
            }
        }
        workOrderRepository.save(order);
        auditService.record("WORK_ORDER_CREATE", "WorkOrder", String.valueOf(order.getId()),
                "Created work order " + order.getOrderNumber());
        return toResponse(order);
    }

    @Override
    @Transactional
    public WorkOrderDtos.WorkOrderResponse update(Long id, WorkOrderDtos.UpdateRequest request) {
        WorkOrder order = find(id);
        if (order.getStatus() == WorkOrderStatus.COMPLETED || order.getStatus() == WorkOrderStatus.CANCELLED) {
            throw new BusinessException("Completed or cancelled work orders cannot be edited");
        }
        if (request.plannedQuantity().compareTo(order.getCompletedQuantity().add(order.getRejectedQuantity())) < 0) {
            throw new BusinessException("Planned quantity cannot be lower than quantities already recorded");
        }
        apply(order, request);
        workOrderRepository.save(order);
        auditService.record("WORK_ORDER_UPDATE", "WorkOrder", String.valueOf(id),
                "Updated work order " + order.getOrderNumber());
        return toResponse(order);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        WorkOrder order = find(id);
        if (order.getStatus() == WorkOrderStatus.DRAFT) {
            materialRepository.deleteByWorkOrderId(id);
            workOrderRepository.delete(order);
            auditService.record("WORK_ORDER_DELETE", "WorkOrder", String.valueOf(id),
                    "Deleted draft work order " + order.getOrderNumber());
        } else {
            cancel(id, "Work order deleted");
        }
    }

    @Override
    @Transactional
    public WorkOrderDtos.WorkOrderResponse start(Long id) {
        WorkOrder order = find(id);
        if (order.getStatus() == WorkOrderStatus.IN_PROGRESS) {
            return toResponse(order);
        }
        if (order.getStatus() == WorkOrderStatus.COMPLETED || order.getStatus() == WorkOrderStatus.CANCELLED) {
            throw new BusinessException("Cannot start a " + order.getStatus() + " work order");
        }
        order.setStatus(WorkOrderStatus.IN_PROGRESS);
        order.setActualStart(Instant.now());
        order.setActualEnd(null);
        order.getProductionLine().setStatus(LineStatus.ACTIVE);
        lineRepository.save(order.getProductionLine());
        workOrderRepository.save(order);
        notificationService.notifyRole(RoleName.PRODUCTION_MANAGER,
                "Work order started", "Work order " + order.getOrderNumber() + " has started on line "
                        + order.getProductionLine().getName(), NotificationType.WORK_ORDER,
                NotificationSeverity.INFO, "/work-orders");
        auditService.record("WORK_ORDER_START", "WorkOrder", String.valueOf(id),
                "Started work order " + order.getOrderNumber());
        broadcast(order);
        return toResponse(order);
    }

    @Override
    @Transactional
    public WorkOrderDtos.WorkOrderResponse hold(Long id, String notes) {
        WorkOrder order = find(id);
        if (order.getStatus() != WorkOrderStatus.IN_PROGRESS) {
            throw new BusinessException("Only in-progress work orders can be put on hold");
        }
        order.setStatus(WorkOrderStatus.ON_HOLD);
        if (notes != null && !notes.isBlank()) {
            order.setNotes(notes);
        }
        workOrderRepository.save(order);
        refreshLineStatus(order.getProductionLine().getId());
        auditService.record("WORK_ORDER_HOLD", "WorkOrder", String.valueOf(id),
                "Put work order " + order.getOrderNumber() + " on hold");
        broadcast(order);
        return toResponse(order);
    }

    @Override
    @Transactional
    public WorkOrderDtos.WorkOrderResponse resume(Long id) {
        WorkOrder order = find(id);
        if (order.getStatus() != WorkOrderStatus.ON_HOLD) {
            throw new BusinessException("Only on-hold work orders can be resumed");
        }
        order.setStatus(WorkOrderStatus.IN_PROGRESS);
        order.getProductionLine().setStatus(LineStatus.ACTIVE);
        lineRepository.save(order.getProductionLine());
        workOrderRepository.save(order);
        auditService.record("WORK_ORDER_RESUME", "WorkOrder", String.valueOf(id),
                "Resumed work order " + order.getOrderNumber());
        broadcast(order);
        return toResponse(order);
    }

    @Override
    @Transactional
    public WorkOrderDtos.WorkOrderResponse complete(Long id, String notes) {
        WorkOrder order = find(id);
        if (order.getStatus() != WorkOrderStatus.IN_PROGRESS && order.getStatus() != WorkOrderStatus.ON_HOLD) {
            throw new BusinessException("Only in-progress or on-hold work orders can be completed");
        }
        order.setStatus(WorkOrderStatus.COMPLETED);
        order.setActualEnd(Instant.now());
        if (notes != null && !notes.isBlank()) {
            order.setNotes(notes);
        }
        workOrderRepository.save(order);
        refreshLineStatus(order.getProductionLine().getId());
        notificationService.notifyRole(RoleName.PRODUCTION_MANAGER,
                "Work order completed", "Work order " + order.getOrderNumber() + " completed with "
                        + order.getCompletedQuantity() + " accepted units and " + order.getRejectedQuantity()
                        + " rejected units.", NotificationType.WORK_ORDER, NotificationSeverity.INFO,
                "/work-orders");
        auditService.record("WORK_ORDER_COMPLETE", "WorkOrder", String.valueOf(id),
                "Completed work order " + order.getOrderNumber());
        broadcast(order);
        return toResponse(order);
    }

    @Override
    @Transactional
    public WorkOrderDtos.WorkOrderResponse cancel(Long id, String notes) {
        WorkOrder order = find(id);
        if (order.getStatus() == WorkOrderStatus.COMPLETED) {
            throw new BusinessException("Completed work orders cannot be cancelled");
        }
        order.setStatus(WorkOrderStatus.CANCELLED);
        order.setActualEnd(Instant.now());
        if (notes != null && !notes.isBlank()) {
            order.setNotes(notes);
        }
        workOrderRepository.save(order);
        refreshLineStatus(order.getProductionLine().getId());
        auditService.record("WORK_ORDER_CANCEL", "WorkOrder", String.valueOf(id),
                "Cancelled work order " + order.getOrderNumber());
        broadcast(order);
        return toResponse(order);
    }

    @Override
    @Transactional
    public WorkOrderDtos.ProgressResponse recordProduction(Long id, WorkOrderDtos.ProductionRecordRequest request,
                                                           ProductionSource source) {
        WorkOrder order = find(id);
        if (order.getStatus() != WorkOrderStatus.IN_PROGRESS) {
            throw new BusinessException("Production can only be recorded for in-progress work orders");
        }
        BigDecimal produced = request.quantityProduced() == null ? BigDecimal.ZERO : request.quantityProduced();
        BigDecimal rejected = request.quantityRejected() == null ? BigDecimal.ZERO : request.quantityRejected();
        if (produced.signum() < 0 || rejected.signum() < 0) {
            throw new BusinessException("Production and rejection quantities cannot be negative");
        }
        if (produced.add(rejected).signum() == 0) {
            throw new BusinessException("At least one produced or rejected unit is required");
        }
        BigDecimal remaining = order.getRemainingQuantity();
        if (produced.add(rejected).compareTo(remaining) > 0) {
            throw new BusinessException("Recorded quantity exceeds the remaining target of " + remaining);
        }
        order.setCompletedQuantity(order.getCompletedQuantity().add(produced));
        order.setRejectedQuantity(order.getRejectedQuantity().add(rejected));
        Shift shift = resolveShift(request.shiftId());
        ProductionLog log = new ProductionLog();
        log.setWorkOrder(order);
        log.setProductionLine(order.getProductionLine());
        log.setShift(shift);
        log.setProductionDate(LocalDate.now());
        log.setQuantityProduced(produced);
        log.setQuantityRejected(rejected);
        log.setSource(source);
        log.setProductionSpeed(calculateSpeed(order, produced, rejected));
        if (shift != null) {
            productionService.recordScheduleProgress(order.getProductionLine().getId(), LocalDate.now(),
                    shift.getId(), produced);
        }
        if (request.recordedByEmployeeId() != null) {
            log.setRecordedBy(employeeRepository.findById(request.recordedByEmployeeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Employee", request.recordedByEmployeeId())));
        }
        if (request.machineId() != null) {
            log.setMachine(machineRepository.findById(request.machineId())
                    .orElseThrow(() -> new ResourceNotFoundException("Machine", request.machineId())));
        }
        productionLogRepository.save(log);
        if (order.getRemainingQuantity().signum() == 0) {
            order.setStatus(WorkOrderStatus.COMPLETED);
            order.setActualEnd(Instant.now());
            refreshLineStatus(order.getProductionLine().getId());
            notificationService.notifyRole(RoleName.PRODUCTION_MANAGER, "Work order target reached",
                    "Work order " + order.getOrderNumber() + " reached its planned quantity.",
                    NotificationType.WORK_ORDER, NotificationSeverity.INFO, "/work-orders");
        }
        workOrderRepository.save(order);
        auditService.record("PRODUCTION_RECORD", "WorkOrder", String.valueOf(id),
                "Recorded " + produced + " accepted and " + rejected + " rejected units (" + source + ")");
        broadcast(order, source == ProductionSource.SIMULATED);
        return progress(id);
    }

    @Override
    @Transactional
    public WorkOrderDtos.MaterialResponse allocateMaterial(Long id, WorkOrderDtos.AllocationRequest request) {
        WorkOrder order = find(id);
        if (order.getStatus() == WorkOrderStatus.COMPLETED || order.getStatus() == WorkOrderStatus.CANCELLED) {
            throw new BusinessException("Materials cannot be allocated to a closed work order");
        }
        if (request.allocatedQuantity().compareTo(request.requiredQuantity()) > 0) {
            throw new BusinessException("Allocated quantity cannot be greater than required quantity");
        }
        RawMaterial material = rawMaterialRepository.findById(request.materialId())
                .orElseThrow(() -> new ResourceNotFoundException("Material", request.materialId()));
        if (request.allocatedQuantity().compareTo(material.getQuantityOnHand()) > 0) {
            throw new BusinessException("Allocated quantity exceeds available stock of " + material.getQuantityOnHand());
        }
        WorkOrderMaterial allocation = materialRepository.findByWorkOrderIdAndMaterialId(id, request.materialId())
                .orElseGet(() -> {
                    WorkOrderMaterial created = new WorkOrderMaterial();
                    created.setWorkOrder(order);
                    created.setMaterial(material);
                    return created;
                });
        allocation.setRequiredQuantity(request.requiredQuantity());
        allocation.setAllocatedQuantity(request.allocatedQuantity());
        materialRepository.save(allocation);
        auditService.record("MATERIAL_ALLOCATE", "WorkOrder", String.valueOf(id),
                "Allocated " + request.allocatedQuantity() + " " + material.getUnit() + " of " + material.getCode());
        return WorkOrderDtos.MaterialResponse.from(allocation);
    }

    @Override
    @Transactional
    public void removeMaterial(Long id, Long materialId) {
        WorkOrderMaterial allocation = materialRepository.findByWorkOrderIdAndMaterialId(id, materialId)
                .orElseThrow(() -> new ResourceNotFoundException("Work order material", materialId));
        if (allocation.getConsumedQuantity().signum() > 0) {
            throw new BusinessException("Materials with recorded consumption cannot be removed");
        }
        materialRepository.delete(allocation);
        auditService.record("MATERIAL_ALLOCATION_REMOVE", "WorkOrder", String.valueOf(id),
                "Removed material " + materialId + " from work order");
    }

    @Override
    @Transactional
    public WorkOrderDtos.ProgressResponse consumeMaterial(Long id, WorkOrderDtos.ConsumeMaterialRequest request) {
        WorkOrder order = find(id);
        if (order.getStatus() == WorkOrderStatus.COMPLETED || order.getStatus() == WorkOrderStatus.CANCELLED) {
            throw new BusinessException("Materials cannot be consumed for a closed work order");
        }
        WorkOrderMaterial allocation = materialRepository.findByWorkOrderIdAndMaterialId(id, request.materialId())
                .orElseThrow(() -> new BusinessException("Material is not allocated to this work order"));
        BigDecimal newConsumed = allocation.getConsumedQuantity().add(request.quantity());
        if (newConsumed.compareTo(allocation.getRequiredQuantity()) > 0) {
            throw new BusinessException("Consumption exceeds the required quantity of " + allocation.getRequiredQuantity());
        }
        inventoryService.consume(request.materialId(), request.quantity(), "WORK_ORDER",
                order.getOrderNumber(), request.notes());
        allocation.setConsumedQuantity(newConsumed);
        materialRepository.save(allocation);
        auditService.record("MATERIAL_CONSUME", "WorkOrder", String.valueOf(id),
                "Consumed " + request.quantity() + " of material " + request.materialId());
        return progress(id);
    }

    @Override
    @Transactional(readOnly = true)
    public WorkOrderDtos.ProgressResponse progress(Long id) {
        WorkOrder order = find(id);
        List<WorkOrderMaterial> materials = materialRepository.findByWorkOrderId(id);
        return new WorkOrderDtos.ProgressResponse(order.getId(), order.getOrderNumber(), order.getPlannedQuantity(),
                order.getCompletedQuantity(), order.getRejectedQuantity(), order.getCompletionPercentage(),
                order.getStatus(), materials.stream().map(WorkOrderDtos.MaterialResponse::from).toList());
    }

    private void apply(WorkOrder order, WorkOrderDtos.CreateRequest request) {
        applyCommon(order, request.productId(), request.lineId(), request.planId(), request.plannedQuantity(),
                request.priority(), request.plannedStart(), request.plannedEnd(), request.supervisorId(),
                request.operatorId(), request.notes());
    }

    private void apply(WorkOrder order, WorkOrderDtos.UpdateRequest request) {
        applyCommon(order, request.productId(), request.lineId(), request.planId(), request.plannedQuantity(),
                request.priority(), request.plannedStart(), request.plannedEnd(), request.supervisorId(),
                request.operatorId(), request.notes());
    }

    private void applyCommon(WorkOrder order, Long productId, Long lineId, Long planId, BigDecimal quantity,
                             Priority priority, LocalDate plannedStart, LocalDate plannedEnd, Long supervisorId,
                             Long operatorId, String notes) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", productId));
        ProductionLine line = lineRepository.findById(lineId)
                .orElseThrow(() -> new ResourceNotFoundException("Production line", lineId));
        order.setProduct(product);
        order.setProductionLine(line);
        order.setProductionPlan(planId == null ? null : planRepository.findById(planId)
                .orElseThrow(() -> new ResourceNotFoundException("Production plan", planId)));
        order.setPlannedQuantity(quantity);
        order.setPriority(priority);
        order.setPlannedStart(plannedStart);
        order.setPlannedEnd(plannedEnd);
        order.setSupervisor(supervisorId == null ? null : employeeRepository.findById(supervisorId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", supervisorId)));
        order.setOperator(operatorId == null ? null : employeeRepository.findById(operatorId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", operatorId)));
        order.setNotes(notes);
    }

    private WorkOrderMaterial buildMaterial(WorkOrder order, Long materialId, BigDecimal required,
                                            BigDecimal allocated) {
        if (allocated.compareTo(required) > 0) {
            throw new BusinessException("Allocated quantity cannot be greater than required quantity");
        }
        RawMaterial material = rawMaterialRepository.findById(materialId)
                .orElseThrow(() -> new ResourceNotFoundException("Material", materialId));
        WorkOrderMaterial allocation = new WorkOrderMaterial();
        allocation.setWorkOrder(order);
        allocation.setMaterial(material);
        allocation.setRequiredQuantity(required);
        allocation.setAllocatedQuantity(allocated);
        return allocation;
    }

    private WorkOrderDtos.WorkOrderResponse toResponse(WorkOrder order) {
        return WorkOrderDtos.WorkOrderResponse.from(order, materialRepository.findByWorkOrderId(order.getId()));
    }

    private WorkOrder find(Long id) {
        return workOrderRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Work order", id));
    }

    private String generateOrderNumber() {
        return "WO-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-"
                + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    private Shift resolveShift(Long shiftId) {
        if (shiftId != null) {
            return shiftRepository.findById(shiftId)
                    .orElseThrow(() -> new ResourceNotFoundException("Shift", shiftId));
        }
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

    private BigDecimal calculateSpeed(WorkOrder order, BigDecimal produced, BigDecimal rejected) {
        Instant reference = order.getActualStart() == null ? Instant.now() : order.getActualStart();
        long minutes = Math.max(1, Duration.between(reference, Instant.now()).toMinutes());
        return produced.add(rejected).multiply(BigDecimal.valueOf(60))
                .divide(BigDecimal.valueOf(minutes), 2, RoundingMode.HALF_UP);
    }

    private void refreshLineStatus(Long lineId) {
        List<WorkOrder> inProgress = workOrderRepository.findByProductionLineIdAndStatus(lineId,
                WorkOrderStatus.IN_PROGRESS);
        ProductionLine line = lineRepository.findById(lineId).orElse(null);
        if (line == null) {
            return;
        }
        line.setStatus(inProgress.isEmpty() ? LineStatus.IDLE : LineStatus.ACTIVE);
        lineRepository.save(line);
    }

    private void broadcast(WorkOrder order) {
        broadcast(order, false);
    }

    private void broadcast(WorkOrder order, boolean simulated) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("type", "WORK_ORDER_UPDATE");
        payload.put("workOrderId", order.getId());
        payload.put("orderNumber", order.getOrderNumber());
        payload.put("lineId", order.getProductionLine().getId());
        payload.put("lineName", order.getProductionLine().getName());
        payload.put("status", order.getStatus().name());
        payload.put("plannedQuantity", order.getPlannedQuantity());
        payload.put("completedQuantity", order.getCompletedQuantity());
        payload.put("rejectedQuantity", order.getRejectedQuantity());
        payload.put("completionPercentage", order.getCompletionPercentage());
        payload.put("simulated", simulated);
        payload.put("timestamp", Instant.now().toString());
        messagingTemplate.convertAndSend("/topic/dashboard", payload);
        messagingTemplate.convertAndSend("/topic/lines/" + order.getProductionLine().getId(), payload);
    }
}
