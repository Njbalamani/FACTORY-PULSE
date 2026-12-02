package com.factorypulse.production.service;

import com.factorypulse.audit.service.AuditService;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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
class ProductionServiceImplTest {

    @Mock private ProductRepository productRepository;
    @Mock private ProductionPlanRepository planRepository;
    @Mock private ProductionScheduleRepository scheduleRepository;
    @Mock private ProductionLineRepository lineRepository;
    @Mock private ShiftRepository shiftRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private AuditService auditService;

    @InjectMocks private ProductionServiceImpl service;

    private Product product;
    private ProductionLine line;
    private Shift morning;
    private Shift evening;
    private ProductionPlan plan;

    @BeforeEach
    void setUp() {
        product = new Product();
        product.setId(1L);
        product.setCode("P1");
        product.setName("Widget");

        line = new ProductionLine();
        line.setId(3L);
        line.setCode("L1");
        line.setName("Line 1");
        line.setCapacityPerHour(BigDecimal.valueOf(100));

        morning = new Shift();
        morning.setId(2L);
        morning.setCode("MORNING");
        morning.setName("Morning");
        morning.setStartTime(LocalTime.of(6, 0));
        morning.setEndTime(LocalTime.of(14, 0));

        evening = new Shift();
        evening.setId(4L);
        evening.setCode("EVENING");
        evening.setName("Evening");
        evening.setStartTime(LocalTime.of(14, 0));
        evening.setEndTime(LocalTime.of(22, 0));

        plan = new ProductionPlan();
        plan.setId(5L);
        plan.setPlanCode("PL-1");
        plan.setName("Week 1");
        plan.setProduct(product);
        plan.setProductionLine(line);
        plan.setPlannedQuantity(BigDecimal.valueOf(100));
        plan.setStartDate(LocalDate.now());
        plan.setEndDate(LocalDate.now());
        plan.setStatus(PlanStatus.DRAFT);
    }

    private ProductionDtos.ProductRequest productRequest(String code, Boolean active) {
        return new ProductionDtos.ProductRequest(code, " Widget ", "Cat", "pcs",
                BigDecimal.valueOf(12), "desc", active);
    }

    private ProductionDtos.PlanRequest planRequest(String code, BigDecimal quantity, LocalDate start, LocalDate end,
                                                   PlanStatus status) {
        return new ProductionDtos.PlanRequest(code, "Plan", 1L, 3L, quantity, start, end, status, null, "notes");
    }

    private ProductionDtos.ScheduleRequest scheduleRequest(Long shiftId, BigDecimal quantity) {
        return new ProductionDtos.ScheduleRequest(5L, LocalDate.now(), shiftId, 3L, quantity,
                ScheduleStatus.PLANNED, null);
    }

    @Test
    void createProductRejectsDuplicateCode() {
        when(productRepository.existsByCodeIgnoreCase("P1")).thenReturn(true);

        assertThatThrownBy(() -> service.createProduct(productRequest("P1", true)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void createProductPersistsAndDefaultsActive() {
        when(productRepository.existsByCodeIgnoreCase(" P1 ")).thenReturn(false);
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> {
            Product saved = inv.getArgument(0);
            saved.setId(6L);
            return saved;
        });

        ProductionDtos.ProductResponse response = service.createProduct(productRequest(" P1 ", null));

        assertThat(response.id()).isEqualTo(6L);
        assertThat(response.code()).isEqualTo("P1");
        assertThat(response.active()).isTrue();
    }

    @Test
    void updateProductRejectsDuplicateCodeChange() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.existsByCodeIgnoreCase("P2")).thenReturn(true);

        assertThatThrownBy(() -> service.updateProduct(1L, productRequest("P2", true)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void updateProductAppliesChanges() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.existsByCodeIgnoreCase("P2")).thenReturn(false);

        ProductionDtos.ProductResponse response = service.updateProduct(1L, productRequest("P2", false));

        assertThat(response.code()).isEqualTo("P2");
        assertThat(response.active()).isFalse();
    }

    @Test
    void deleteProductDeactivates() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        service.deleteProduct(1L);

        assertThat(product.isActive()).isFalse();
        verify(productRepository).save(product);
    }

    @Test
    void activeProductsMapsList() {
        when(productRepository.findByActiveTrueOrderByNameAsc()).thenReturn(List.of(product));

        assertThat(service.activeProducts()).hasSize(1);
    }

    @Test
    void createPlanRejectsDuplicateCode() {
        when(planRepository.existsByPlanCodeIgnoreCase("PL-1")).thenReturn(true);

        assertThatThrownBy(() -> service.createPlan(planRequest("PL-1", BigDecimal.TEN,
                LocalDate.now(), LocalDate.now(), PlanStatus.DRAFT)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void createPlanRejectsEndBeforeStart() {
        when(planRepository.existsByPlanCodeIgnoreCase("PL-1")).thenReturn(false);

        assertThatThrownBy(() -> service.createPlan(planRequest("PL-1", BigDecimal.TEN,
                LocalDate.now(), LocalDate.now().minusDays(1), PlanStatus.DRAFT)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("End date");
    }

    @Test
    void createPlanPersistsAndComputesDailyTarget() {
        when(planRepository.existsByPlanCodeIgnoreCase(" PL-1 ")).thenReturn(false);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(lineRepository.findById(3L)).thenReturn(Optional.of(line));
        when(planRepository.save(any(ProductionPlan.class))).thenAnswer(inv -> {
            ProductionPlan saved = inv.getArgument(0);
            saved.setId(7L);
            return saved;
        });

        ProductionDtos.PlanResponse response = service.createPlan(planRequest(" PL-1 ", BigDecimal.valueOf(300),
                LocalDate.now(), LocalDate.now().plusDays(2), PlanStatus.DRAFT));

        assertThat(response.id()).isEqualTo(7L);
        assertThat(response.planCode()).isEqualTo("PL-1");
        assertThat(response.productId()).isEqualTo(1L);
        assertThat(response.lineId()).isEqualTo(3L);
        assertThat(response.dailyTarget()).isEqualByComparingTo(BigDecimal.valueOf(100));
    }

    @Test
    void createPlanRejectsMissingProduct() {
        when(planRepository.existsByPlanCodeIgnoreCase("PL-1")).thenReturn(false);
        when(productRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createPlan(planRequest("PL-1", BigDecimal.TEN,
                LocalDate.now(), LocalDate.now(), PlanStatus.DRAFT)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updatePlanRejectsEndBeforeStart() {
        when(planRepository.findById(5L)).thenReturn(Optional.of(plan));

        assertThatThrownBy(() -> service.updatePlan(5L, planRequest("PL-1", BigDecimal.TEN,
                LocalDate.now(), LocalDate.now().minusDays(1), PlanStatus.APPROVED)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void deletePlanRemovesWhenNoSchedules() {
        when(planRepository.findById(5L)).thenReturn(Optional.of(plan));
        when(scheduleRepository.findByProductionPlanIdOrderByScheduleDateAscShiftStartTimeAsc(5L))
                .thenReturn(List.of());

        service.deletePlan(5L);

        verify(planRepository).delete(plan);
        verify(planRepository, never()).save(plan);
    }

    @Test
    void deletePlanCancelsWhenSchedulesExist() {
        ProductionSchedule schedule = new ProductionSchedule();
        schedule.setId(8L);
        schedule.setProductionPlan(plan);
        schedule.setShift(morning);
        schedule.setProductionLine(line);
        schedule.setScheduleDate(LocalDate.now());
        schedule.setPlannedQuantity(BigDecimal.TEN);
        when(planRepository.findById(5L)).thenReturn(Optional.of(plan));
        when(scheduleRepository.findByProductionPlanIdOrderByScheduleDateAscShiftStartTimeAsc(5L))
                .thenReturn(List.of(schedule));

        service.deletePlan(5L);

        assertThat(plan.getStatus()).isEqualTo(PlanStatus.CANCELLED);
        verify(planRepository).save(plan);
        verify(planRepository, never()).delete(plan);
    }

    @Test
    void generateSchedulesRejectsCancelledPlan() {
        plan.setStatus(PlanStatus.CANCELLED);
        when(planRepository.findById(5L)).thenReturn(Optional.of(plan));

        assertThatThrownBy(() -> service.generateSchedules(5L, null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("cancelled");
    }

    @Test
    void generateSchedulesRejectsWhenNoShiftsAvailable() {
        when(planRepository.findById(5L)).thenReturn(Optional.of(plan));
        when(shiftRepository.findByActiveTrueOrderByStartTimeAsc()).thenReturn(List.of());

        assertThatThrownBy(() -> service.generateSchedules(5L, null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("No active shifts");
    }

    @Test
    void generateSchedulesCreatesSchedulesAndApprovesDraft() {
        when(planRepository.findById(5L)).thenReturn(Optional.of(plan));
        when(shiftRepository.findByActiveTrueOrderByStartTimeAsc()).thenReturn(List.of(morning));
        when(scheduleRepository.existsByProductionPlanIdAndShiftIdAndScheduleDate(eq(5L), eq(2L), any()))
                .thenReturn(false);

        List<ProductionDtos.ScheduleResponse> created = service.generateSchedules(5L, null);

        assertThat(created).hasSize(1);
        assertThat(created.get(0).plannedQuantity()).isEqualByComparingTo(BigDecimal.valueOf(100));
        assertThat(created.get(0).shiftId()).isEqualTo(2L);
        assertThat(plan.getStatus()).isEqualTo(PlanStatus.APPROVED);
        verify(scheduleRepository).save(any(ProductionSchedule.class));
        verify(planRepository).save(plan);
    }

    @Test
    void generateSchedulesRejectsWhenPerShiftExceedsCapacity() {
        plan.setPlannedQuantity(BigDecimal.valueOf(10000));
        when(planRepository.findById(5L)).thenReturn(Optional.of(plan));
        when(shiftRepository.findByActiveTrueOrderByStartTimeAsc()).thenReturn(List.of(morning));
        when(scheduleRepository.existsByProductionPlanIdAndShiftIdAndScheduleDate(eq(5L), eq(2L), any()))
                .thenReturn(false);

        assertThatThrownBy(() -> service.generateSchedules(5L, null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("exceeds line capacity");
    }

    @Test
    void createScheduleRejectsDuplicate() {
        when(scheduleRepository.existsByProductionPlanIdAndShiftIdAndScheduleDate(5L, 2L, LocalDate.now()))
                .thenReturn(true);

        assertThatThrownBy(() -> service.createSchedule(scheduleRequest(2L, BigDecimal.TEN)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void createScheduleResolvesRelationships() {
        when(scheduleRepository.existsByProductionPlanIdAndShiftIdAndScheduleDate(5L, 2L, LocalDate.now()))
                .thenReturn(false);
        when(planRepository.findById(5L)).thenReturn(Optional.of(plan));
        when(shiftRepository.findById(2L)).thenReturn(Optional.of(morning));
        when(lineRepository.findById(3L)).thenReturn(Optional.of(line));

        ProductionDtos.ScheduleResponse response = service.createSchedule(scheduleRequest(2L, BigDecimal.TEN));

        assertThat(response.planId()).isEqualTo(5L);
        assertThat(response.shiftId()).isEqualTo(2L);
        assertThat(response.lineId()).isEqualTo(3L);
        assertThat(response.completedQuantity()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void capacityComputesCommittedAndAvailable() {
        when(lineRepository.findById(3L)).thenReturn(Optional.of(line));
        when(shiftRepository.findByActiveTrueOrderByStartTimeAsc()).thenReturn(List.of(morning, evening));
        ProductionSchedule first = new ProductionSchedule();
        first.setPlannedQuantity(BigDecimal.valueOf(50));
        ProductionSchedule second = new ProductionSchedule();
        second.setPlannedQuantity(BigDecimal.valueOf(20));
        when(scheduleRepository.findByProductionLineIdAndScheduleDate(3L, LocalDate.now()))
                .thenReturn(List.of(first, second));

        ProductionDtos.CapacityResponse response = service.capacity(3L, LocalDate.now());

        assertThat(response.availableHours()).isEqualTo(16L);
        assertThat(response.theoreticalCapacity()).isEqualByComparingTo(BigDecimal.valueOf(1600));
        assertThat(response.committedQuantity()).isEqualByComparingTo(BigDecimal.valueOf(70));
        assertThat(response.availableCapacity()).isEqualByComparingTo(BigDecimal.valueOf(1530));
        assertThat(response.overCapacity()).isFalse();
    }

    @Test
    void capacityRejectsMissingLine() {
        when(lineRepository.findById(3L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.capacity(3L, LocalDate.now()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void recordScheduleProgressIgnoresInvalidInput() {
        service.recordScheduleProgress(3L, LocalDate.now(), null, BigDecimal.TEN);
        service.recordScheduleProgress(3L, LocalDate.now(), 2L, null);
        service.recordScheduleProgress(3L, LocalDate.now(), 2L, BigDecimal.ZERO);

        verify(scheduleRepository, never()).findByProductionLineIdAndScheduleDate(any(), any());
    }

    @Test
    void recordScheduleProgressUpdatesMatchingShift() {
        ProductionSchedule schedule = new ProductionSchedule();
        schedule.setId(8L);
        schedule.setShift(morning);
        schedule.setProductionLine(line);
        schedule.setScheduleDate(LocalDate.now());
        schedule.setPlannedQuantity(BigDecimal.valueOf(100));
        schedule.setCompletedQuantity(BigDecimal.valueOf(40));
        schedule.setStatus(ScheduleStatus.PLANNED);
        when(scheduleRepository.findByProductionLineIdAndScheduleDate(3L, LocalDate.now()))
                .thenReturn(List.of(schedule));

        service.recordScheduleProgress(3L, LocalDate.now(), 2L, BigDecimal.valueOf(20));

        assertThat(schedule.getCompletedQuantity()).isEqualByComparingTo(BigDecimal.valueOf(60));
        assertThat(schedule.getStatus()).isEqualTo(ScheduleStatus.IN_PROGRESS);
        verify(scheduleRepository).save(schedule);
    }

    @Test
    void recordScheduleProgressCapsCompletionAndMarksCompleted() {
        ProductionSchedule schedule = new ProductionSchedule();
        schedule.setId(8L);
        schedule.setShift(morning);
        schedule.setProductionLine(line);
        schedule.setScheduleDate(LocalDate.now());
        schedule.setPlannedQuantity(BigDecimal.valueOf(100));
        schedule.setCompletedQuantity(BigDecimal.valueOf(90));
        schedule.setStatus(ScheduleStatus.IN_PROGRESS);
        when(scheduleRepository.findByProductionLineIdAndScheduleDate(3L, LocalDate.now()))
                .thenReturn(List.of(schedule));

        service.recordScheduleProgress(3L, LocalDate.now(), 2L, BigDecimal.valueOf(20));

        assertThat(schedule.getCompletedQuantity()).isEqualByComparingTo(BigDecimal.valueOf(100));
        assertThat(schedule.getStatus()).isEqualTo(ScheduleStatus.COMPLETED);
    }

    @Test
    void schedulesRequireExistingPlan() {
        when(planRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.schedules(99L)).isInstanceOf(ResourceNotFoundException.class);
    }
}
