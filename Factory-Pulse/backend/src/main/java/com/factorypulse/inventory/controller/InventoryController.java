package com.factorypulse.inventory.controller;

import com.factorypulse.common.dto.PageResponse;
import com.factorypulse.common.enums.TransactionType;
import com.factorypulse.inventory.dto.InventoryDtos;
import com.factorypulse.inventory.service.InventoryService;
import com.factorypulse.materials.dto.MaterialDtos;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api/inventory")
@Tag(name = "Inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/transactions")
    @PreAuthorize("hasAuthority('INVENTORY_READ')")
    public ResponseEntity<PageResponse<InventoryDtos.TransactionResponse>> transactions(
            @RequestParam(required = false) Long materialId,
            @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @PageableDefault(size = 30, sort = "transactionTime") Pageable pageable) {
        return ResponseEntity.ok(inventoryService.transactions(materialId, type, from, to, pageable));
    }

    @PostMapping("/stock-in")
    @PreAuthorize("hasAuthority('INVENTORY_WRITE')")
    public ResponseEntity<InventoryDtos.TransactionResponse> stockIn(
            @Valid @RequestBody MaterialDtos.StockInRequest request) {
        return ResponseEntity.ok(inventoryService.stockIn(request));
    }

    @PostMapping("/adjust")
    @PreAuthorize("hasAuthority('INVENTORY_WRITE')")
    public ResponseEntity<InventoryDtos.TransactionResponse> adjust(
            @Valid @RequestBody MaterialDtos.StockAdjustmentRequest request) {
        return ResponseEntity.ok(inventoryService.adjust(request));
    }

    @PostMapping("/consume")
    @PreAuthorize("hasAuthority('INVENTORY_WRITE')")
    public ResponseEntity<InventoryDtos.ConsumptionResponse> consume(
            @Valid @RequestBody MaterialDtos.StockInRequest request) {
        return ResponseEntity.ok(inventoryService.consume(request));
    }
}
