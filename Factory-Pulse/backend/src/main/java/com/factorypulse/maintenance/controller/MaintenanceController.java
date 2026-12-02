package com.factorypulse.maintenance.controller;

import com.factorypulse.common.dto.ApiMessage;
import com.factorypulse.common.dto.PageResponse;
import com.factorypulse.common.enums.MaintenanceStatus;
import com.factorypulse.common.enums.MaintenanceType;
import com.factorypulse.maintenance.dto.MaintenanceDtos;
import com.factorypulse.maintenance.service.MaintenanceService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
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

import java.util.List;

@RestController
@RequestMapping("/api/maintenance")
@Tag(name = "Maintenance")
public class MaintenanceController {

    private final MaintenanceService maintenanceService;

    public MaintenanceController(MaintenanceService maintenanceService) {
        this.maintenanceService = maintenanceService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('MAINTENANCE_READ')")
    public ResponseEntity<PageResponse<MaintenanceDtos.MaintenanceResponse>> list(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(required = false) MaintenanceStatus status,
            @RequestParam(required = false) Long machineId,
            @RequestParam(required = false) MaintenanceType type,
            @PageableDefault(size = 20, sort = "scheduledDate") Pageable pageable) {
        return ResponseEntity.ok(maintenanceService.search(search, status, machineId, type, pageable));
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAuthority('MAINTENANCE_READ')")
    public ResponseEntity<MaintenanceDtos.MaintenanceSummary> summary() {
        return ResponseEntity.ok(maintenanceService.summary());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('MAINTENANCE_READ')")
    public ResponseEntity<MaintenanceDtos.MaintenanceResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(maintenanceService.get(id));
    }

    @GetMapping("/machine/{machineId}")
    @PreAuthorize("hasAuthority('MAINTENANCE_READ')")
    public ResponseEntity<List<MaintenanceDtos.MaintenanceResponse>> history(@PathVariable Long machineId) {
        return ResponseEntity.ok(maintenanceService.machineHistory(machineId));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('MAINTENANCE_WRITE')")
    public ResponseEntity<MaintenanceDtos.MaintenanceResponse> create(
            @Valid @RequestBody MaintenanceDtos.MaintenanceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(maintenanceService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('MAINTENANCE_WRITE')")
    public ResponseEntity<MaintenanceDtos.MaintenanceResponse> update(
            @PathVariable Long id, @Valid @RequestBody MaintenanceDtos.MaintenanceRequest request) {
        return ResponseEntity.ok(maintenanceService.update(id, request));
    }

    @PostMapping("/breakdown")
    @PreAuthorize("hasAuthority('MAINTENANCE_WRITE')")
    public ResponseEntity<MaintenanceDtos.MaintenanceResponse> breakdown(
            @Valid @RequestBody MaintenanceDtos.BreakdownRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(maintenanceService.reportBreakdown(request));
    }

    @PostMapping("/{id}/start")
    @PreAuthorize("hasAuthority('MAINTENANCE_WRITE')")
    public ResponseEntity<MaintenanceDtos.MaintenanceResponse> start(@PathVariable Long id) {
        return ResponseEntity.ok(maintenanceService.start(id));
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasAuthority('MAINTENANCE_WRITE')")
    public ResponseEntity<MaintenanceDtos.MaintenanceResponse> complete(
            @PathVariable Long id, @Valid @RequestBody MaintenanceDtos.CompleteRequest request) {
        return ResponseEntity.ok(maintenanceService.complete(id, request));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('MAINTENANCE_WRITE')")
    public ResponseEntity<MaintenanceDtos.MaintenanceResponse> cancel(@PathVariable Long id) {
        return ResponseEntity.ok(maintenanceService.cancel(id));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('MAINTENANCE_WRITE')")
    public ResponseEntity<ApiMessage> delete(@PathVariable Long id) {
        maintenanceService.delete(id);
        return ResponseEntity.ok(new ApiMessage("Maintenance order deleted"));
    }
}
