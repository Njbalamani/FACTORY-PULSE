package com.factorypulse.inventory.service;

import com.factorypulse.audit.service.AuditService;
import com.factorypulse.common.dto.PageResponse;
import com.factorypulse.common.enums.NotificationSeverity;
import com.factorypulse.common.enums.NotificationType;
import com.factorypulse.common.enums.RoleName;
import com.factorypulse.common.enums.TransactionType;
import com.factorypulse.common.exception.BusinessException;
import com.factorypulse.common.exception.ResourceNotFoundException;
import com.factorypulse.inventory.dto.InventoryDtos;
import com.factorypulse.inventory.entity.InventoryTransaction;
import com.factorypulse.inventory.repository.InventoryTransactionRepository;
import com.factorypulse.materials.dto.MaterialDtos;
import com.factorypulse.materials.entity.RawMaterial;
import com.factorypulse.materials.repository.RawMaterialRepository;
import com.factorypulse.notifications.service.NotificationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

@Service
public class InventoryServiceImpl implements InventoryService {

    private final InventoryTransactionRepository transactionRepository;
    private final RawMaterialRepository materialRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public InventoryServiceImpl(InventoryTransactionRepository transactionRepository,
                                RawMaterialRepository materialRepository,
                                NotificationService notificationService, AuditService auditService) {
        this.transactionRepository = transactionRepository;
        this.materialRepository = materialRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<InventoryDtos.TransactionResponse> transactions(Long materialId, TransactionType type,
                                                                        Instant from, Instant to, Pageable pageable) {
        Page<InventoryTransaction> page = transactionRepository.filter(materialId, type, from, to, pageable);
        return PageResponse.from(page, InventoryDtos.TransactionResponse::from);
    }

    @Override
    @Transactional
    public InventoryDtos.TransactionResponse stockIn(MaterialDtos.StockInRequest request) {
        RawMaterial material = lockMaterial(request.materialId());
        BigDecimal before = material.getQuantityOnHand();
        BigDecimal after = before.add(request.quantity());
        material.setQuantityOnHand(after);
        materialRepository.save(material);
        InventoryTransaction transaction = transaction(material, TransactionType.STOCK_IN, request.quantity(),
                before, after, null, request.reference(), request.notes());
        transactionRepository.save(transaction);
        auditService.record("STOCK_IN", "RawMaterial", String.valueOf(material.getId()),
                "Stock in " + request.quantity() + " " + material.getUnit() + " for " + material.getCode());
        return InventoryDtos.TransactionResponse.from(transaction);
    }

    @Override
    @Transactional
    public InventoryDtos.TransactionResponse adjust(MaterialDtos.StockAdjustmentRequest request) {
        RawMaterial material = lockMaterial(request.materialId());
        BigDecimal before = material.getQuantityOnHand();
        BigDecimal delta = request.newQuantity().subtract(before);
        if (delta.signum() == 0) {
            throw new BusinessException("New quantity is the same as the current stock");
        }
        material.setQuantityOnHand(request.newQuantity());
        materialRepository.save(material);
        InventoryTransaction transaction = transaction(material, TransactionType.ADJUSTMENT, delta,
                before, request.newQuantity(), "MANUAL_ADJUSTMENT", null, request.reason());
        transactionRepository.save(transaction);
        auditService.record("STOCK_ADJUST", "RawMaterial", String.valueOf(material.getId()),
                "Adjusted stock from " + before + " to " + request.newQuantity() + " for " + material.getCode());
        return InventoryDtos.TransactionResponse.from(transaction);
    }

    @Override
    @Transactional
    public InventoryDtos.ConsumptionResponse consume(Long materialId, BigDecimal quantity,
                                                     String referenceType, String referenceId, String notes) {
        if (quantity == null || quantity.signum() <= 0) {
            throw new BusinessException("Consumption quantity must be greater than zero");
        }
        RawMaterial material = lockMaterial(materialId);
        BigDecimal before = material.getQuantityOnHand();
        if (before.compareTo(quantity) < 0) {
            throw new BusinessException("Insufficient stock for " + material.getName()
                    + ": available " + before + ", requested " + quantity);
        }
        BigDecimal after = before.subtract(quantity);
        material.setQuantityOnHand(after);
        materialRepository.save(material);
        InventoryTransaction transaction = transaction(material, TransactionType.CONSUMPTION, quantity,
                before, after, referenceType, referenceId, notes);
        transactionRepository.save(transaction);
        if (before.compareTo(material.getReorderLevel()) > 0
                && after.compareTo(material.getReorderLevel()) <= 0) {
            String message = String.format("Material %s (%s) is at or below reorder level. On hand: %s %s.",
                    material.getName(), material.getCode(), after, material.getUnit());
            notificationService.notifyRole(RoleName.WAREHOUSE_MANAGER, "Low stock alert", message,
                    NotificationType.LOW_STOCK, NotificationSeverity.WARNING, "/inventory");
            notificationService.notifyRole(RoleName.ADMIN, "Low stock alert", message,
                    NotificationType.LOW_STOCK, NotificationSeverity.WARNING, "/inventory");
        }
        auditService.record("MATERIAL_CONSUME", "RawMaterial", String.valueOf(materialId),
                "Consumed " + quantity + " " + material.getUnit() + " for " + referenceType + " " + referenceId);
        return new InventoryDtos.ConsumptionResponse(material.getId(), material.getName(), material.getUnit(),
                quantity, after, material.isLowStock());
    }

    @Override
    @Transactional
    public InventoryDtos.ConsumptionResponse consume(MaterialDtos.StockInRequest request) {
        return consume(request.materialId(), request.quantity(), "MANUAL", null, request.notes());
    }

    private RawMaterial lockMaterial(Long id) {
        return materialRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Material", id));
    }

    private InventoryTransaction transaction(RawMaterial material, TransactionType type, BigDecimal quantity,
                                             BigDecimal before, BigDecimal after, String referenceType,
                                             String referenceId, String notes) {
        InventoryTransaction transaction = new InventoryTransaction();
        transaction.setMaterial(material);
        transaction.setType(type);
        transaction.setQuantity(quantity);
        transaction.setQuantityBefore(before);
        transaction.setQuantityAfter(after);
        transaction.setReferenceType(referenceType);
        transaction.setReferenceId(referenceId);
        transaction.setNotes(notes);
        transaction.setPerformedBy(SecurityContextHolder.getContext().getAuthentication() == null
                ? "system" : SecurityContextHolder.getContext().getAuthentication().getName());
        return transaction;
    }
}
