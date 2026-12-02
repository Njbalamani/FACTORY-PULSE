package com.factorypulse.production.controller;

import com.factorypulse.common.dto.ApiMessage;
import com.factorypulse.common.dto.PageResponse;
import com.factorypulse.common.enums.PlanStatus;
import com.factorypulse.production.dto.ProductionDtos;
import com.factorypulse.production.service.ProductionService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/production-plans")
@Tag(name = "Production Planning")
public class ProductionPlanController {

    private final ProductionService productionService;

    public ProductionPlanController(ProductionService productionService) {
        this.productionService = productionService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('PRODUCTION_READ')")
    public ResponseEntity<PageResponse<ProductionDtos.PlanResponse>> list(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(required = false) PlanStatus status,
            @RequestParam(required = false) Long lineId,
            @PageableDefault(size = 20, sort = "startDate") Pageable pageable) {
        return ResponseEntity.ok(productionService.plans(search, status, lineId, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('PRODUCTION_READ')")
    public ResponseEntity<ProductionDtos.PlanResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(productionService.getPlan(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('PRODUCTION_WRITE')")
    public ResponseEntity<ProductionDtos.PlanResponse> create(
            @Valid @RequestBody ProductionDtos.PlanRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productionService.createPlan(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('PRODUCTION_WRITE')")
    public ResponseEntity<ProductionDtos.PlanResponse> update(
            @PathVariable Long id, @Valid @RequestBody ProductionDtos.PlanRequest request) {
        return ResponseEntity.ok(productionService.updatePlan(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('PRODUCTION_WRITE')")
    public ResponseEntity<ApiMessage> delete(@PathVariable Long id) {
        productionService.deletePlan(id);
        return ResponseEntity.ok(new ApiMessage("Production plan deleted or cancelled"));
    }

    @GetMapping("/{id}/schedules")
    @PreAuthorize("hasAuthority('PRODUCTION_READ')")
    public ResponseEntity<List<ProductionDtos.ScheduleResponse>> schedules(@PathVariable Long id) {
        return ResponseEntity.ok(productionService.schedules(id));
    }

    @PostMapping("/{id}/generate-schedules")
    @PreAuthorize("hasAuthority('PRODUCTION_WRITE')")
    public ResponseEntity<List<ProductionDtos.ScheduleResponse>> generate(
            @PathVariable Long id, @RequestBody(required = false) List<Long> shiftIds) {
        return ResponseEntity.ok(productionService.generateSchedules(id, shiftIds));
    }

    @GetMapping("/capacity")
    @PreAuthorize("hasAuthority('PRODUCTION_READ')")
    public ResponseEntity<ProductionDtos.CapacityResponse> capacity(
            @RequestParam Long lineId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(productionService.capacity(lineId, date));
    }
}
