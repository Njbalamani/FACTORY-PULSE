package com.factorypulse.production.controller;

import com.factorypulse.common.dto.ApiMessage;
import com.factorypulse.production.dto.ProductionDtos;
import com.factorypulse.production.service.ProductionService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/production-schedules")
@Tag(name = "Production Schedules")
public class ProductionScheduleController {

    private final ProductionService productionService;

    public ProductionScheduleController(ProductionService productionService) {
        this.productionService = productionService;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('PRODUCTION_WRITE')")
    public ResponseEntity<ProductionDtos.ScheduleResponse> create(
            @Valid @RequestBody ProductionDtos.ScheduleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productionService.createSchedule(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('PRODUCTION_WRITE')")
    public ResponseEntity<ProductionDtos.ScheduleResponse> update(
            @PathVariable Long id, @Valid @RequestBody ProductionDtos.ScheduleRequest request) {
        return ResponseEntity.ok(productionService.updateSchedule(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('PRODUCTION_WRITE')")
    public ResponseEntity<ApiMessage> delete(@PathVariable Long id) {
        productionService.deleteSchedule(id);
        return ResponseEntity.ok(new ApiMessage("Production schedule deleted"));
    }
}
