package com.factorypulse.workorders.service;

import com.factorypulse.audit.service.AuditService;
import com.factorypulse.common.enums.Priority;
import com.factorypulse.common.enums.ProductionSource;
import com.factorypulse.common.enums.WorkOrderStatus;
import com.factorypulse.common.exception.BusinessException;
import com.factorypulse.employees.repository.EmployeeRepository;
import com.factorypulse.inventory.service.InventoryService;
import com.factorypulse.machines.repository.MachineRepository;
import com.factorypulse.materials.entity.RawMaterial;
import com.factorypulse.materials.repository.RawMaterialRepository;
import com.factorypulse.notifications.service.NotificationService;
import com.factorypulse.production.entity.Product;
import com.factorypulse.production.repository.ProductRepository;
import com.factorypulse.production.repository.ProductionPlanRepository;
import com.factorypulse.production.service.ProductionService;
import com.factorypulse.productionlines.entity.ProductionLine;
import com.factorypulse.productionlines.repository.ProductionLineRepository;
import com.factorypulse.productionlines.repository.ProductionLogRepository;
import com.factorypulse.shifts.repository.ShiftRepository;
import com.factorypulse.workorders.dto.WorkOrderDtos;
import com.factorypulse.workorders.entity.WorkOrder;
import com.factorypulse.workorders.entity.WorkOrderMaterial;
import com.factorypulse.workorders.repository.WorkOrderMaterialRepository;
import com.factorypulse.workorders.repository.WorkOrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkOrderServiceImplTest {

    @Mock private WorkOrderRepository workOrderRepository;
    @Mock private WorkOrderMaterialRepository materialRepository;
    @Mock private ProductRepository productRepository;
    @Mock private ProductionPlanRepository planRepository;
    @Mock private ProductionLineRepository lineRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private RawMaterialRepository rawMaterialRepository;
    @Mock private MachineRepository machineRepository;
    @Mock private ShiftRepository shiftRepository;
    @Mock private ProductionLogRepository productionLogRepository;
    @Mock private ProductionService productionService;
    @Mock private InventoryService inventoryService;
    @Mock private NotificationService notificationService;
    @Mock private AuditService auditService;
    @Mock private SimpMessagingTemplate messagingTemplate;

    @InjectMocks private WorkOrderServiceImpl service;

    private Product product;
    private ProductionLine line;

    @BeforeEach
    void setUp() {
        product = new Product();
        product.setId(10L);
        product.setCode("PRD-100");
        product.setName("Widget X100");
        product.setUnit("pcs");

        line = new ProductionLine();
        line.setId(20L);
        line.setCode("LINE-A");
        line.setName("Assembly Line A");
    }

    private WorkOrder order(long id, WorkOrderStatus status) {
        WorkOrder order = new WorkOrder();
        order.setId(id);
        order.setOrderNumber("WO-0001");
        order.setProduct(product);
        order.setProductionLine(line);
        order.setPlannedQuantity(new BigDecimal("100"));
        order.setCompletedQuantity(new BigDecimal("10"));
        order.setRejectedQuantity(new BigDecimal("2"));
        order.setPriority(Priority.MEDIUM);
        order.setStatus(status);
        order.setPlannedStart(LocalDate.now());
        order.setPlannedEnd(LocalDate.now().plusDays(3));
        return order;
    }

    private WorkOrderDtos.CreateRequest createRequest(String number, LocalDate start, LocalDate end) {
        return new WorkOrderDtos.CreateRequest(number, 10L, 20L, null, new BigDecimal("50"), Priority.HIGH,
                start, end, null, null, "test", null);
    }

    @Test
    void createRejectsEndDateBeforeStartDate() {
        WorkOrderDtos.CreateRequest request = createRequest("WO-NEW", LocalDate.now(),
                LocalDate.now().minusDays(1));

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("end date");
        verify(workOrderRepository, never()).save(any());
    }

    @Test
    void createRejectsDuplicateOrderNumber() {
        when(workOrderRepository.existsByOrderNumberIgnoreCase("WO-DUP")).thenReturn(true);

        assertThatThrownBy(() -> service.create(createRequest("WO-DUP", LocalDate.now(),
                LocalDate.now().plusDays(2))))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("already exists");
        verify(workOrderRepository, never()).save(any());
    }

    @Test
    void createPersistsDraftWorkOrder() {
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        when(lineRepository.findById(20L)).thenReturn(Optional.of(line));
        when(workOrderRepository.existsByOrderNumberIgnoreCase("WO-NEW")).thenReturn(false);

        WorkOrderDtos.WorkOrderResponse response = service.create(
                createRequest("WO-NEW", LocalDate.now(), LocalDate.now().plusDays(2)));

        assertThat(response.orderNumber()).isEqualTo("WO-NEW");
        assertThat(response.status()).isEqualTo(WorkOrderStatus.DRAFT);
        assertThat(response.plannedQuantity()).isEqualByComparingTo("50");
        assertThat(response.productName()).isEqualTo("Widget X100");
        assertThat(response.lineName()).isEqualTo("Assembly Line A");
        verify(workOrderRepository).save(any(WorkOrder.class));
        verify(auditService).record(eq("WORK_ORDER_CREATE"), eq("WorkOrder"), any(), anyString());
    }

    @Test
    void updateRejectsCompletedWorkOrder() {
        WorkOrder order = order(1L, WorkOrderStatus.COMPLETED);
        when(workOrderRepository.findById(1L)).thenReturn(Optional.of(order));
        WorkOrderDtos.UpdateRequest request = new WorkOrderDtos.UpdateRequest(10L, 20L, null,
                new BigDecimal("100"), Priority.MEDIUM, LocalDate.now(), LocalDate.now().plusDays(2),
                null, null, null);

        assertThatThrownBy(() -> service.update(1L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("cannot be edited");
    }

    @Test
    void updateRejectsPlannedQuantityBelowRecorded() {
        WorkOrder order = order(1L, WorkOrderStatus.IN_PROGRESS);
        order.setCompletedQuantity(new BigDecimal("40"));
        order.setRejectedQuantity(new BigDecimal("10"));
        when(workOrderRepository.findById(1L)).thenReturn(Optional.of(order));
        WorkOrderDtos.UpdateRequest request = new WorkOrderDtos.UpdateRequest(10L, 20L, null,
                new BigDecimal("45"), Priority.MEDIUM, LocalDate.now(), LocalDate.now().plusDays(2),
                null, null, null);

        assertThatThrownBy(() -> service.update(1L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("already recorded");
    }

    @Test
    void startRejectsCompletedWorkOrder() {
        when(workOrderRepository.findById(1L)).thenReturn(Optional.of(order(1L, WorkOrderStatus.COMPLETED)));

        assertThatThrownBy(() -> service.start(1L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Cannot start");
    }

    @Test
    void startMovesDraftToInProgress() {
        when(workOrderRepository.findById(1L)).thenReturn(Optional.of(order(1L, WorkOrderStatus.DRAFT)));

        WorkOrderDtos.WorkOrderResponse response = service.start(1L);

        assertThat(response.status()).isEqualTo(WorkOrderStatus.IN_PROGRESS);
        assertThat(response.actualStart()).isNotNull();
        verify(workOrderRepository).save(any(WorkOrder.class));
        verify(lineRepository).save(any(ProductionLine.class));
        verify(messagingTemplate).convertAndSend(eq("/topic/dashboard"), any(Object.class));
    }

    @Test
    void holdRequiresInProgressWorkOrder() {
        when(workOrderRepository.findById(1L)).thenReturn(Optional.of(order(1L, WorkOrderStatus.DRAFT)));

        assertThatThrownBy(() -> service.hold(1L, "pause"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("in-progress");
    }

    @Test
    void resumeRequiresOnHoldWorkOrder() {
        when(workOrderRepository.findById(1L)).thenReturn(Optional.of(order(1L, WorkOrderStatus.IN_PROGRESS)));

        assertThatThrownBy(() -> service.resume(1L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("on-hold");
    }

    @Test
    void completeRequiresInProgressOrOnHoldWorkOrder() {
        when(workOrderRepository.findById(1L)).thenReturn(Optional.of(order(1L, WorkOrderStatus.RELEASED)));

        assertThatThrownBy(() -> service.complete(1L, null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("completed");
    }

    @Test
    void recordProductionRequiresInProgressWorkOrder() {
        when(workOrderRepository.findById(1L)).thenReturn(Optional.of(order(1L, WorkOrderStatus.DRAFT)));
        WorkOrderDtos.ProductionRecordRequest request = new WorkOrderDtos.ProductionRecordRequest(
                BigDecimal.TEN, BigDecimal.ZERO, null, null, null, null);

        assertThatThrownBy(() -> service.recordProduction(1L, request, ProductionSource.MANUAL))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("in-progress");
    }

    @Test
    void recordProductionRejectsNegativeQuantities() {
        WorkOrder order = order(1L, WorkOrderStatus.IN_PROGRESS);
        when(workOrderRepository.findById(1L)).thenReturn(Optional.of(order));
        WorkOrderDtos.ProductionRecordRequest request = new WorkOrderDtos.ProductionRecordRequest(
                new BigDecimal("-1"), BigDecimal.ZERO, null, null, null, null);

        assertThatThrownBy(() -> service.recordProduction(1L, request, ProductionSource.MANUAL))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("negative");
    }

    @Test
    void recordProductionRejectsEmptyRecord() {
        WorkOrder order = order(1L, WorkOrderStatus.IN_PROGRESS);
        when(workOrderRepository.findById(1L)).thenReturn(Optional.of(order));
        WorkOrderDtos.ProductionRecordRequest request = new WorkOrderDtos.ProductionRecordRequest(
                BigDecimal.ZERO, BigDecimal.ZERO, null, null, null, null);

        assertThatThrownBy(() -> service.recordProduction(1L, request, ProductionSource.MANUAL))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("At least one");
    }

    @Test
    void recordProductionRejectsQuantityAboveRemaining() {
        WorkOrder order = order(1L, WorkOrderStatus.IN_PROGRESS);
        order.setCompletedQuantity(BigDecimal.ZERO);
        order.setRejectedQuantity(BigDecimal.ZERO);
        when(workOrderRepository.findById(1L)).thenReturn(Optional.of(order));
        WorkOrderDtos.ProductionRecordRequest request = new WorkOrderDtos.ProductionRecordRequest(
                new BigDecimal("101"), BigDecimal.ZERO, null, null, null, null);

        assertThatThrownBy(() -> service.recordProduction(1L, request, ProductionSource.MANUAL))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("remaining target");
    }

    @Test
    void recordProductionUpdatesQuantitiesAndLogsEntry() {
        WorkOrder order = order(1L, WorkOrderStatus.IN_PROGRESS);
        order.setCompletedQuantity(BigDecimal.ZERO);
        order.setRejectedQuantity(BigDecimal.ZERO);
        when(workOrderRepository.findById(1L)).thenReturn(Optional.of(order));
        WorkOrderDtos.ProductionRecordRequest request = new WorkOrderDtos.ProductionRecordRequest(
                new BigDecimal("10"), new BigDecimal("1"), null, null, null, null);

        WorkOrderDtos.ProgressResponse response = service.recordProduction(1L, request, ProductionSource.MANUAL);

        assertThat(response.completedQuantity()).isEqualByComparingTo("10");
        assertThat(response.rejectedQuantity()).isEqualByComparingTo("1");
        assertThat(response.status()).isEqualTo(WorkOrderStatus.IN_PROGRESS);
        verify(productionLogRepository).save(any());
        verify(workOrderRepository).save(order);
    }

    @Test
    void recordProductionAutoCompletesWhenTargetReached() {
        WorkOrder order = order(1L, WorkOrderStatus.IN_PROGRESS);
        order.setPlannedQuantity(new BigDecimal("10"));
        order.setCompletedQuantity(BigDecimal.ZERO);
        order.setRejectedQuantity(BigDecimal.ZERO);
        when(workOrderRepository.findById(1L)).thenReturn(Optional.of(order));
        WorkOrderDtos.ProductionRecordRequest request = new WorkOrderDtos.ProductionRecordRequest(
                new BigDecimal("10"), BigDecimal.ZERO, null, null, null, null);

        WorkOrderDtos.ProgressResponse response = service.recordProduction(1L, request, ProductionSource.MANUAL);

        assertThat(response.status()).isEqualTo(WorkOrderStatus.COMPLETED);
        assertThat(order.getActualEnd()).isNotNull();
        verify(notificationService).notifyRole(eq(com.factorypulse.common.enums.RoleName.PRODUCTION_MANAGER),
                anyString(), anyString(), any(), any(), anyString());
    }

    @Test
    void allocateMaterialRejectsGreaterThanRequired() {
        when(workOrderRepository.findById(1L)).thenReturn(Optional.of(order(1L, WorkOrderStatus.IN_PROGRESS)));
        WorkOrderDtos.AllocationRequest request = new WorkOrderDtos.AllocationRequest(30L,
                new BigDecimal("10"), new BigDecimal("11"));

        assertThatThrownBy(() -> service.allocateMaterial(1L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("greater than required");
    }

    @Test
    void allocateMaterialRejectsGreaterThanAvailableStock() {
        when(workOrderRepository.findById(1L)).thenReturn(Optional.of(order(1L, WorkOrderStatus.IN_PROGRESS)));
        RawMaterial material = material(new BigDecimal("30"));
        when(rawMaterialRepository.findById(30L)).thenReturn(Optional.of(material));
        WorkOrderDtos.AllocationRequest request = new WorkOrderDtos.AllocationRequest(30L,
                new BigDecimal("50"), new BigDecimal("40"));

        assertThatThrownBy(() -> service.allocateMaterial(1L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("available stock");
    }

    @Test
    void allocateMaterialCreatesAllocation() {
        when(workOrderRepository.findById(1L)).thenReturn(Optional.of(order(1L, WorkOrderStatus.IN_PROGRESS)));
        RawMaterial material = material(new BigDecimal("100"));
        when(rawMaterialRepository.findById(30L)).thenReturn(Optional.of(material));
        when(materialRepository.findByWorkOrderIdAndMaterialId(1L, 30L)).thenReturn(Optional.empty());
        WorkOrderDtos.AllocationRequest request = new WorkOrderDtos.AllocationRequest(30L,
                new BigDecimal("50"), new BigDecimal("40"));

        WorkOrderDtos.MaterialResponse response = service.allocateMaterial(1L, request);

        assertThat(response.materialId()).isEqualTo(30L);
        assertThat(response.requiredQuantity()).isEqualByComparingTo("50");
        assertThat(response.allocatedQuantity()).isEqualByComparingTo("40");
        assertThat(response.remainingRequired()).isEqualByComparingTo("50");
        verify(materialRepository).save(any(WorkOrderMaterial.class));
    }

    @Test
    void consumeMaterialRequiresExistingAllocation() {
        when(workOrderRepository.findById(1L)).thenReturn(Optional.of(order(1L, WorkOrderStatus.IN_PROGRESS)));
        when(materialRepository.findByWorkOrderIdAndMaterialId(1L, 30L)).thenReturn(Optional.empty());
        WorkOrderDtos.ConsumeMaterialRequest request = new WorkOrderDtos.ConsumeMaterialRequest(30L,
                new BigDecimal("3"), null);

        assertThatThrownBy(() -> service.consumeMaterial(1L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("not allocated");
    }

    @Test
    void consumeMaterialRejectsConsumptionAboveRequired() {
        WorkOrder order = order(1L, WorkOrderStatus.IN_PROGRESS);
        when(workOrderRepository.findById(1L)).thenReturn(Optional.of(order));
        WorkOrderMaterial allocation = new WorkOrderMaterial();
        allocation.setWorkOrder(order);
        allocation.setMaterial(material(new BigDecimal("100")));
        allocation.setRequiredQuantity(new BigDecimal("10"));
        allocation.setConsumedQuantity(new BigDecimal("5"));
        when(materialRepository.findByWorkOrderIdAndMaterialId(1L, 30L)).thenReturn(Optional.of(allocation));
        WorkOrderDtos.ConsumeMaterialRequest request = new WorkOrderDtos.ConsumeMaterialRequest(30L,
                new BigDecimal("6"), null);

        assertThatThrownBy(() -> service.consumeMaterial(1L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("exceeds the required");
    }

    @Test
    void consumeMaterialRecordsConsumptionAndReturnsProgress() {
        WorkOrder order = order(1L, WorkOrderStatus.IN_PROGRESS);
        when(workOrderRepository.findById(1L)).thenReturn(Optional.of(order));
        WorkOrderMaterial allocation = new WorkOrderMaterial();
        allocation.setWorkOrder(order);
        allocation.setMaterial(material(new BigDecimal("100")));
        allocation.setRequiredQuantity(new BigDecimal("10"));
        when(materialRepository.findByWorkOrderIdAndMaterialId(1L, 30L)).thenReturn(Optional.of(allocation));
        when(materialRepository.findByWorkOrderId(1L)).thenReturn(List.of(allocation));
        WorkOrderDtos.ConsumeMaterialRequest request = new WorkOrderDtos.ConsumeMaterialRequest(30L,
                new BigDecimal("3"), "issue to line");

        WorkOrderDtos.ProgressResponse response = service.consumeMaterial(1L, request);

        assertThat(allocation.getConsumedQuantity()).isEqualByComparingTo("3");
        assertThat(response.materials()).hasSize(1);
        verify(inventoryService).consume(eq(30L), eq(new BigDecimal("3")), eq("WORK_ORDER"),
                eq("WO-0001"), eq("issue to line"));
        verify(materialRepository).save(allocation);
    }

    @Test
    void removeMaterialRejectsConsumedAllocation() {
        WorkOrderMaterial allocation = new WorkOrderMaterial();
        allocation.setConsumedQuantity(new BigDecimal("1"));
        when(materialRepository.findByWorkOrderIdAndMaterialId(1L, 30L)).thenReturn(Optional.of(allocation));

        assertThatThrownBy(() -> service.removeMaterial(1L, 30L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("consumption");
    }

    @Test
    void removeMaterialDeletesUnconsumedAllocation() {
        WorkOrderMaterial allocation = new WorkOrderMaterial();
        allocation.setConsumedQuantity(BigDecimal.ZERO);
        when(materialRepository.findByWorkOrderIdAndMaterialId(1L, 30L)).thenReturn(Optional.of(allocation));

        service.removeMaterial(1L, 30L);

        verify(materialRepository).delete(allocation);
    }

    private RawMaterial material(BigDecimal quantityOnHand) {
        RawMaterial material = new RawMaterial();
        material.setId(30L);
        material.setCode("RM-STEEL");
        material.setName("Cold Rolled Steel");
        material.setUnit("kg");
        material.setQuantityOnHand(quantityOnHand);
        material.setReorderLevel(new BigDecimal("10"));
        return material;
    }
}
