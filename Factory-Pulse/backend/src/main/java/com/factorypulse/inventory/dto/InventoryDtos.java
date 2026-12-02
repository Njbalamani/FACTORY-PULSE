package com.factorypulse.inventory.dto;

import com.factorypulse.common.enums.TransactionType;
import com.factorypulse.inventory.entity.InventoryTransaction;

import java.math.BigDecimal;
import java.time.Instant;

public final class InventoryDtos {

    private InventoryDtos() {
    }

    public record TransactionResponse(
            Long id,
            Long materialId,
            String materialCode,
            String materialName,
            String unit,
            TransactionType type,
            BigDecimal quantity,
            BigDecimal quantityBefore,
            BigDecimal quantityAfter,
            String referenceType,
            String referenceId,
            String performedBy,
            Instant transactionTime,
            String notes
    ) {
        public static TransactionResponse from(InventoryTransaction tx) {
            return new TransactionResponse(tx.getId(), tx.getMaterial().getId(), tx.getMaterial().getCode(),
                    tx.getMaterial().getName(), tx.getMaterial().getUnit(), tx.getType(), tx.getQuantity(),
                    tx.getQuantityBefore(), tx.getQuantityAfter(), tx.getReferenceType(), tx.getReferenceId(),
                    tx.getPerformedBy(), tx.getTransactionTime(), tx.getNotes());
        }
    }

    public record ConsumptionResponse(
            Long materialId,
            String materialName,
            String unit,
            BigDecimal consumedQuantity,
            BigDecimal remainingStock,
            boolean lowStock
    ) {
    }
}
