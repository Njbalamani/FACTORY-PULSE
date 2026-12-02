package com.factorypulse.inventory.service;

import com.factorypulse.common.dto.PageResponse;
import com.factorypulse.common.enums.TransactionType;
import com.factorypulse.inventory.dto.InventoryDtos;
import com.factorypulse.materials.dto.MaterialDtos;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.Instant;

public interface InventoryService {

    PageResponse<InventoryDtos.TransactionResponse> transactions(Long materialId, TransactionType type,
                                                                 Instant from, Instant to, Pageable pageable);

    InventoryDtos.TransactionResponse stockIn(MaterialDtos.StockInRequest request);

    InventoryDtos.TransactionResponse adjust(MaterialDtos.StockAdjustmentRequest request);

    InventoryDtos.ConsumptionResponse consume(Long materialId, BigDecimal quantity,
                                              String referenceType, String referenceId, String notes);

    InventoryDtos.ConsumptionResponse consume(MaterialDtos.StockInRequest request);
}
