package com.factorypulse.inventory.service;

import com.factorypulse.audit.service.AuditService;
import com.factorypulse.common.enums.NotificationSeverity;
import com.factorypulse.common.enums.NotificationType;
import com.factorypulse.common.enums.RoleName;
import com.factorypulse.common.enums.TransactionType;
import com.factorypulse.common.exception.BusinessException;
import com.factorypulse.inventory.dto.InventoryDtos;
import com.factorypulse.inventory.repository.InventoryTransactionRepository;
import com.factorypulse.materials.dto.MaterialDtos;
import com.factorypulse.materials.entity.RawMaterial;
import com.factorypulse.materials.repository.RawMaterialRepository;
import com.factorypulse.notifications.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InventoryServiceImplTest {

    @Mock private InventoryTransactionRepository transactionRepository;
    @Mock private RawMaterialRepository materialRepository;
    @Mock private NotificationService notificationService;
    @Mock private AuditService auditService;

    @InjectMocks private InventoryServiceImpl service;

    private RawMaterial material;

    @BeforeEach
    void setUp() {
        material = new RawMaterial();
        material.setId(1L);
        material.setCode("RM-STEEL");
        material.setName("Cold Rolled Steel");
        material.setUnit("kg");
        material.setQuantityOnHand(new BigDecimal("100"));
        material.setReorderLevel(new BigDecimal("50"));
    }

    @Test
    void stockInIncreasesStockAndRecordsTransaction() {
        when(materialRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(material));

        InventoryDtos.TransactionResponse response = service.stockIn(
                new MaterialDtos.StockInRequest(1L, new BigDecimal("20"), "PO-1", "restock"));

        assertThat(material.getQuantityOnHand()).isEqualByComparingTo("120");
        assertThat(response.type()).isEqualTo(TransactionType.STOCK_IN);
        assertThat(response.quantity()).isEqualByComparingTo("20");
        assertThat(response.quantityBefore()).isEqualByComparingTo("100");
        assertThat(response.quantityAfter()).isEqualByComparingTo("120");
        verify(materialRepository).save(material);
        verify(transactionRepository).save(any());
    }

    @Test
    void adjustRejectsUnchangedQuantity() {
        when(materialRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(material));

        assertThatThrownBy(() -> service.adjust(
                new MaterialDtos.StockAdjustmentRequest(1L, new BigDecimal("100"), "cycle count")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("same as the current stock");
    }

    @Test
    void adjustStoresNegativeDeltaForDecrease() {
        when(materialRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(material));

        InventoryDtos.TransactionResponse response = service.adjust(
                new MaterialDtos.StockAdjustmentRequest(1L, new BigDecimal("80"), "shrinkage"));

        assertThat(response.type()).isEqualTo(TransactionType.ADJUSTMENT);
        assertThat(response.quantity()).isEqualByComparingTo("-20");
        assertThat(response.quantityAfter()).isEqualByComparingTo("80");
        assertThat(material.getQuantityOnHand()).isEqualByComparingTo("80");
    }

    @Test
    void consumeRejectsNonPositiveQuantity() {
        assertThatThrownBy(() -> service.consume(1L, BigDecimal.ZERO, "MANUAL", null, null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("greater than zero");
        verify(materialRepository, never()).findByIdForUpdate(any());
    }

    @Test
    void consumeRejectsInsufficientStock() {
        material.setQuantityOnHand(new BigDecimal("5"));
        when(materialRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(material));

        assertThatThrownBy(() -> service.consume(1L, new BigDecimal("10"), "WORK_ORDER", "WO-1", null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Insufficient stock");
    }

    @Test
    void consumeRaisesLowStockAlertWhenCrossingReorderLevel() {
        material.setQuantityOnHand(new BigDecimal("120"));
        when(materialRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(material));

        InventoryDtos.ConsumptionResponse response = service.consume(1L, new BigDecimal("80"),
                "WORK_ORDER", "WO-1", null);

        assertThat(response.remainingStock()).isEqualByComparingTo("40");
        assertThat(response.lowStock()).isTrue();
        verify(notificationService, times(2)).notifyRole(any(RoleName.class), anyString(), anyString(),
                eq(NotificationType.LOW_STOCK), eq(NotificationSeverity.WARNING), eq("/inventory"));
        verify(notificationService).notifyRole(eq(RoleName.WAREHOUSE_MANAGER), anyString(), anyString(),
                eq(NotificationType.LOW_STOCK), eq(NotificationSeverity.WARNING), eq("/inventory"));
        verify(notificationService).notifyRole(eq(RoleName.ADMIN), anyString(), anyString(),
                eq(NotificationType.LOW_STOCK), eq(NotificationSeverity.WARNING), eq("/inventory"));
    }

    @Test
    void consumeDoesNotAlertWhileStockStaysAboveReorderLevel() {
        material.setQuantityOnHand(new BigDecimal("100"));
        when(materialRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(material));

        InventoryDtos.ConsumptionResponse response = service.consume(1L, new BigDecimal("10"),
                "WORK_ORDER", "WO-1", null);

        assertThat(response.remainingStock()).isEqualByComparingTo("90");
        assertThat(response.lowStock()).isFalse();
        verify(notificationService, never()).notifyRole(any(), anyString(), anyString(), any(), any(), anyString());
    }

    @Test
    void adjustRecordsAuditEvent() {
        when(materialRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(material));

        service.adjust(new MaterialDtos.StockAdjustmentRequest(1L, new BigDecimal("60"), "count"));

        verify(auditService).record(eq("STOCK_ADJUST"), eq("RawMaterial"), eq("1"), anyString());
    }
}
