package com.factorypulse.production.service;

import com.factorypulse.audit.service.AuditService;
import com.factorypulse.common.dto.PageResponse;
import com.factorypulse.common.enums.PlanStatus;
import com.factorypulse.common.enums.ScheduleStatus;
import com.factorypulse.common.exception.BusinessException;
import com.factorypulse.common.exception.ResourceNotFoundException;
import com.factorypulse.employees.repository.EmployeeRepository;
import com.factorypulse.production.dto.ProductionDtos;
import com.factorypulse.production.entity.Product;
import com.factorypulse.production.entity.ProductionPlan;
import com.factorypulse.production.entity.ProductionSchedule;
import com.factorypulse.production.repository.ProductRepository;
import com.factorypulse.production.repository.ProductionPlanRepository;
import com.factorypulse.production.repository.ProductionScheduleRepository;
import com.factorypulse.productionlines.entity.ProductionLine;
import com.factorypulse.productionlines.repository.ProductionLineRepository;
import com.factorypulse.shifts.entity.Shift;
import com.factorypulse.shifts.repository.ShiftRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
public class ProductionServiceImpl implements ProductionService {

    private final ProductRepository productRepository;
    private final ProductionPlanRepository planRepository;
    private final ProductionScheduleRepository scheduleRepository;
    private final ProductionLineRepository lineRepository;
    private final ShiftRepository shiftRepository;
    private final EmployeeRepository employeeRepository;
    private final AuditService auditService;

    public ProductionServiceImpl(ProductRepository productRepository, ProductionPlanRepository planRepository,
                                 ProductionScheduleRepository scheduleRepository,
                                 ProductionLineRepository lineRepository, ShiftRepository shiftRepository,
                                 EmployeeRepository employeeRepository, AuditService auditService) {
        this.productRepository = productRepository;
        this.planRepository = planRepository;
        this.scheduleRepository = scheduleRepository;
        this.lineRepository = lineRepository;
        this.shiftRepository = shiftRepository;
        this.employeeRepository = employeeRepository;
        this.auditService = auditService;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ProductionDtos.ProductResponse> searchProducts(String search, Pageable pageable) {
        Page<Product> page = productRepository.search(search == null ? "" : search.trim(), pageable);
        return PageResponse.from(page, ProductionDtos.ProductResponse::from);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductionDtos.ProductResponse> activeProducts() {
        return productRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(ProductionDtos.ProductResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProductionDtos.ProductResponse getProduct(Long id) {
        return ProductionDtos.ProductResponse.from(findProduct(id));
    }

    @Override
    @Transactional
    public ProductionDtos.ProductResponse createProduct(ProductionDtos.ProductRequest request) {
        if (productRepository.existsByCodeIgnoreCase(request.code())) {
            throw new BusinessException("Product code already exists");
        }
        Product product = new Product();
        apply(product, request);
        productRepository.save(product);
        auditService.record("PRODUCT_CREATE", "Product", String.valueOf(product.getId()),
                "Created product " + product.getCode());
        return ProductionDtos.ProductResponse.from(product);
    }

    @Override
    @Transactional
    public ProductionDtos.ProductResponse updateProduct(Long id, ProductionDtos.ProductRequest request) {
        Product product = findProduct(id);
        if (!product.getCode().equalsIgnoreCase(request.code()) && productRepository.existsByCodeIgnoreCase(request.code())) {
            throw new BusinessException("Product code already exists");
        }
        apply(product, request);
        productRepository.save(product);
        auditService.record("PRODUCT_UPDATE", "Product", String.valueOf(id), "Updated product " + product.getCode());
        return ProductionDtos.ProductResponse.from(product);
    }

    @Override
    @Transactional
    public void deleteProduct(Long id) {
        Product product = findProduct(id);
        product.setActive(false);
        productRepository.save(product);
        auditService.record("PRODUCT_DEACTIVATE", "Product", String.valueOf(id),
                "Deactivated product " + product.getCode());
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ProductionDtos.PlanResponse> plans(String search, PlanStatus status, Long lineId,
                                                            Pageable pageable) {
        Page<ProductionPlan> page = planRepository.filter(search == null ? "" : search.trim(), status, lineId, pageable);
        return PageResponse.from(page, plan -> ProductionDtos.PlanResponse.from(plan, completedForPlan(plan.getId())));
    }

    @Override
    @Transactional(readOnly = true)
    public ProductionDtos.PlanResponse getPlan(Long id) {
        ProductionPlan plan = findPlan(id);
        return ProductionDtos.PlanResponse.from(plan, completedForPlan(id));
    }

    @Override
    @Transactional
    public ProductionDtos.PlanResponse createPlan(ProductionDtos.PlanRequest request) {
        if (planRepository.existsByPlanCodeIgnoreCase(request.planCode())) {
            throw new BusinessException("Plan code already exists");
        }
        validateDates(request.startDate(), request.endDate());
        ProductionPlan plan = new ProductionPlan();
        apply(plan, request);
        planRepository.save(plan);
        auditService.record("PLAN_CREATE", "ProductionPlan", String.valueOf(plan.getId()),
                "Created production plan " + plan.getPlanCode());
        return ProductionDtos.PlanResponse.from(plan, BigDecimal.ZERO);
    }

    @Override
    @Transactional
    public ProductionDtos.PlanResponse updatePlan(Long id, ProductionDtos.PlanRequest request) {
        ProductionPlan plan = findPlan(id);
        if (!plan.getPlanCode().equalsIgnoreCase(request.planCode())
                && planRepository.existsByPlanCodeIgnoreCase(request.planCode())) {
            throw new BusinessException("Plan code already exists");
        }
        validateDates(request.startDate(), request.endDate());
        apply(plan, request);
        planRepository.save(plan);
        auditService.record("PLAN_UPDATE", "ProductionPlan", String.valueOf(id),
                "Updated production plan " + plan.getPlanCode());
        return ProductionDtos.PlanResponse.from(plan, completedForPlan(id));
    }

    @Override
    @Transactional
    public void deletePlan(Long id) {
        ProductionPlan plan = findPlan(id);
        if (scheduleRepository.findByProductionPlanIdOrderByScheduleDateAscShiftStartTimeAsc(id).isEmpty()) {
            planRepository.delete(plan);
            auditService.record("PLAN_DELETE", "ProductionPlan", String.valueOf(id),
                    "Deleted production plan " + plan.getPlanCode());
        } else {
            plan.setStatus(PlanStatus.CANCELLED);
            planRepository.save(plan);
            auditService.record("PLAN_CANCEL", "ProductionPlan", String.valueOf(id),
                    "Cancelled production plan with schedules " + plan.getPlanCode());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductionDtos.ScheduleResponse> schedules(Long planId) {
        findPlan(planId);
        return scheduleRepository.findByProductionPlanIdOrderByScheduleDateAscShiftStartTimeAsc(planId).stream()
                .map(ProductionDtos.ScheduleResponse::from).toList();
    }

    @Override
    @Transactional
    public List<ProductionDtos.ScheduleResponse> generateSchedules(Long planId, List<Long> shiftIds) {
        ProductionPlan plan = findPlan(planId);
        if (plan.getStatus() == PlanStatus.CANCELLED) {
            throw new BusinessException("Cannot generate schedules for a cancelled plan");
        }
        List<Shift> shifts = (shiftIds == null || shiftIds.isEmpty())
                ? shiftRepository.findByActiveTrueOrderByStartTimeAsc()
                : shiftIds.stream().map(this::findShift).toList();
        if (shifts.isEmpty()) {
            throw new BusinessException("No active shifts available");
        }
        long days = ChronoUnit.DAYS.between(plan.getStartDate(), plan.getEndDate()) + 1;
        BigDecimal perShift = plan.getPlannedQuantity()
                .divide(BigDecimal.valueOf(days * shifts.size()), 3, RoundingMode.HALF_UP);
        List<ProductionDtos.ScheduleResponse> created = new ArrayList<>();
        LocalDate date = plan.getStartDate();
        while (!date.isAfter(plan.getEndDate())) {
            for (Shift shift : shifts) {
                if (!scheduleRepository.existsByProductionPlanIdAndShiftIdAndScheduleDate(
                        planId, shift.getId(), date)) {
                    BigDecimal capacity = plan.getProductionLine().getCapacityPerHour()
                            .multiply(BigDecimal.valueOf(shiftHours(shift)));
                    if (perShift.compareTo(capacity) > 0) {
                        throw new BusinessException("Planned quantity per shift (" + perShift
                                + ") exceeds line capacity (" + capacity + ") for shift " + shift.getCode());
                    }
                    ProductionSchedule schedule = new ProductionSchedule();
                    schedule.setProductionPlan(plan);
                    schedule.setScheduleDate(date);
                    schedule.setShift(shift);
                    schedule.setProductionLine(plan.getProductionLine());
                    schedule.setPlannedQuantity(perShift);
                    schedule.setStatus(ScheduleStatus.PLANNED);
                    scheduleRepository.save(schedule);
                    created.add(ProductionDtos.ScheduleResponse.from(schedule));
                }
            }
            date = date.plusDays(1);
        }
        if (plan.getStatus() == PlanStatus.DRAFT) {
            plan.setStatus(PlanStatus.APPROVED);
            planRepository.save(plan);
        }
        auditService.record("SCHEDULE_GENERATE", "ProductionPlan", String.valueOf(planId),
                "Generated " + created.size() + " production schedules");
        return created;
    }

    @Override
    @Transactional
    public ProductionDtos.ScheduleResponse createSchedule(ProductionDtos.ScheduleRequest request) {
        if (scheduleRepository.existsByProductionPlanIdAndShiftIdAndScheduleDate(
                request.planId(), request.shiftId(), request.scheduleDate())) {
            throw new BusinessException("A schedule already exists for this plan, date and shift");
        }
        ProductionSchedule schedule = new ProductionSchedule();
        apply(schedule, request);
        scheduleRepository.save(schedule);
        auditService.record("SCHEDULE_CREATE", "ProductionSchedule", String.valueOf(schedule.getId()),
                "Created production schedule");
        return ProductionDtos.ScheduleResponse.from(schedule);
    }

    @Override
    @Transactional
    public ProductionDtos.ScheduleResponse updateSchedule(Long id, ProductionDtos.ScheduleRequest request) {
        ProductionSchedule schedule = scheduleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Production schedule", id));
        apply(schedule, request);
        scheduleRepository.save(schedule);
        auditService.record("SCHEDULE_UPDATE", "ProductionSchedule", String.valueOf(id),
                "Updated production schedule");
        return ProductionDtos.ScheduleResponse.from(schedule);
    }

    @Override
    @Transactional
    public void deleteSchedule(Long id) {
        ProductionSchedule schedule = scheduleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Production schedule", id));
        scheduleRepository.delete(schedule);
        auditService.record("SCHEDULE_DELETE", "ProductionSchedule", String.valueOf(id), "Deleted production schedule");
    }

    @Override
    @Transactional(readOnly = true)
    public ProductionDtos.CapacityResponse capacity(Long lineId, LocalDate date) {
        ProductionLine line = lineRepository.findById(lineId)
                .orElseThrow(() -> new ResourceNotFoundException("Production line", lineId));
        List<Shift> shifts = shiftRepository.findByActiveTrueOrderByStartTimeAsc();
        long hours = shifts.stream().mapToLong(this::shiftHours).sum();
        BigDecimal theoretical = line.getCapacityPerHour().multiply(BigDecimal.valueOf(hours));
        BigDecimal committed = scheduleRepository.findByProductionLineIdAndScheduleDate(lineId, date).stream()
                .map(ProductionSchedule::getPlannedQuantity).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal available = theoretical.subtract(committed);
        return new ProductionDtos.CapacityResponse(lineId, line.getName(), date, line.getCapacityPerHour(),
                hours, theoretical, committed, available.max(BigDecimal.ZERO), committed.compareTo(theoretical) > 0);
    }

    @Override
    @Transactional
    public void recordScheduleProgress(Long lineId, LocalDate date, Long shiftId, BigDecimal produced) {
        if (shiftId == null || produced == null || produced.signum() <= 0) {
            return;
        }
        scheduleRepository.findByProductionLineIdAndScheduleDate(lineId, date).stream()
                .filter(s -> s.getShift().getId().equals(shiftId))
                .findFirst()
                .ifPresent(schedule -> {
                    BigDecimal completed = schedule.getCompletedQuantity().add(produced)
                            .min(schedule.getPlannedQuantity());
                    schedule.setCompletedQuantity(completed);
                    if (completed.compareTo(schedule.getPlannedQuantity()) >= 0) {
                        schedule.setStatus(ScheduleStatus.COMPLETED);
                    } else if (completed.signum() > 0) {
                        schedule.setStatus(ScheduleStatus.IN_PROGRESS);
                    }
                    scheduleRepository.save(schedule);
                });
    }

    private BigDecimal completedForPlan(Long planId) {
        return scheduleRepository.findByProductionPlanIdOrderByScheduleDateAscShiftStartTimeAsc(planId).stream()
                .map(ProductionSchedule::getCompletedQuantity).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void apply(Product product, ProductionDtos.ProductRequest request) {
        product.setCode(request.code().trim());
        product.setName(request.name().trim());
        product.setCategory(request.category().trim());
        product.setUnit(request.unit().trim());
        product.setStandardCycleTimeSeconds(request.standardCycleTimeSeconds());
        product.setDescription(request.description());
        product.setActive(request.active() == null || request.active());
    }

    private void apply(ProductionPlan plan, ProductionDtos.PlanRequest request) {
        plan.setPlanCode(request.planCode().trim());
        plan.setName(request.name().trim());
        plan.setProduct(findProduct(request.productId()));
        plan.setProductionLine(lineRepository.findById(request.lineId())
                .orElseThrow(() -> new ResourceNotFoundException("Production line", request.lineId())));
        plan.setPlannedQuantity(request.plannedQuantity());
        plan.setStartDate(request.startDate());
        plan.setEndDate(request.endDate());
        plan.setStatus(request.status());
        plan.setManager(request.managerId() == null ? null : employeeRepository.findById(request.managerId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee", request.managerId())));
        plan.setNotes(request.notes());
    }

    private void apply(ProductionSchedule schedule, ProductionDtos.ScheduleRequest request) {
        ProductionPlan plan = findPlan(request.planId());
        schedule.setProductionPlan(plan);
        schedule.setScheduleDate(request.scheduleDate());
        schedule.setShift(findShift(request.shiftId()));
        schedule.setProductionLine(lineRepository.findById(request.lineId())
                .orElseThrow(() -> new ResourceNotFoundException("Production line", request.lineId())));
        schedule.setPlannedQuantity(request.plannedQuantity());
        schedule.setStatus(request.status());
        schedule.setNotes(request.notes());
    }

    private void validateDates(LocalDate start, LocalDate end) {
        if (end.isBefore(start)) {
            throw new BusinessException("End date cannot be before start date");
        }
    }

    private int shiftHours(Shift shift) {
        LocalTime start = shift.getStartTime();
        LocalTime end = shift.getEndTime();
        long minutes = Duration.between(start, end).toMinutes();
        if (minutes <= 0) {
            minutes += Duration.ofDays(1).toMinutes();
        }
        return Math.max(1, (int) Math.ceil(minutes / 60.0));
    }

    private Product findProduct(Long id) {
        return productRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Product", id));
    }

    private ProductionPlan findPlan(Long id) {
        return planRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Production plan", id));
    }

    private Shift findShift(Long id) {
        return shiftRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Shift", id));
    }
}
