package com.factorypulse.workorders.controller;

import com.factorypulse.common.dto.ApiMessage;
import com.factorypulse.common.dto.PageResponse;
import com.factorypulse.common.enums.Priority;
import com.factorypulse.common.enums.ProductionSource;
import com.factorypulse.common.enums.WorkOrderStatus;
import com.factorypulse.workorders.dto.WorkOrderDtos;
import com.factorypulse.workorders.service.WorkOrderService;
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

@RestController
@RequestMapping("/api/work-orders")
@Tag(name = "Work Orders", description = "Manufacturing work-order lifecycle, production output and material consumption")
public class WorkOrderController {

    private final WorkOrderService workOrderService;

    public WorkOrderController(WorkOrderService workOrderService) {
        this.workOrderService = workOrderService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('WORK_ORDER_READ')")
    public ResponseEntity<PageResponse<WorkOrderDtos.WorkOrderResponse>> list(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(required = false) WorkOrderStatus status,
            @RequestParam(required = false) Long lineId,
            @RequestParam(required = false) Priority priority,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @PageableDefault(size = 20, sort = "plannedStart") Pageable pageable) {
        return ResponseEntity.ok(workOrderService.search(search, status, lineId, priority, from, to, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('WORK_ORDER_READ')")
    public ResponseEntity<WorkOrderDtos.WorkOrderResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(workOrderService.get(id));
    }

    @GetMapping("/{id}/progress")
    @PreAuthorize("hasAuthority('WORK_ORDER_READ')")
    public ResponseEntity<WorkOrderDtos.ProgressResponse> progress(@PathVariable Long id) {
        return ResponseEntity.ok(workOrderService.progress(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('WORK_ORDER_WRITE')")
    public ResponseEntity<WorkOrderDtos.WorkOrderResponse> create(
            @Valid @RequestBody WorkOrderDtos.CreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(workOrderService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('WORK_ORDER_WRITE')")
    public ResponseEntity<WorkOrderDtos.WorkOrderResponse> update(
            @PathVariable Long id, @Valid @RequestBody WorkOrderDtos.UpdateRequest request) {
        return ResponseEntity.ok(workOrderService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('WORK_ORDER_WRITE')")
    public ResponseEntity<ApiMessage> delete(@PathVariable Long id) {
        workOrderService.delete(id);
        return ResponseEntity.ok(new ApiMessage("Work order deleted or cancelled"));
    }

    @PostMapping("/{id}/start")
    @PreAuthorize("hasAuthority('WORK_ORDER_WRITE')")
    public ResponseEntity<WorkOrderDtos.WorkOrderResponse> start(@PathVariable Long id) {
        return ResponseEntity.ok(workOrderService.start(id));
    }

    @PostMapping("/{id}/hold")
    @PreAuthorize("hasAuthority('WORK_ORDER_WRITE')")
    public ResponseEntity<WorkOrderDtos.WorkOrderResponse> hold(@PathVariable Long id,
                                                               @RequestBody(required = false)
                                                               WorkOrderDtos.StatusChangeRequest request) {
        return ResponseEntity.ok(workOrderService.hold(id, request == null ? null : request.notes()));
    }

    @PostMapping("/{id}/resume")
    @PreAuthorize("hasAuthority('WORK_ORDER_WRITE')")
    public ResponseEntity<WorkOrderDtos.WorkOrderResponse> resume(@PathVariable Long id) {
        return ResponseEntity.ok(workOrderService.resume(id));
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasAuthority('WORK_ORDER_WRITE')")
    public ResponseEntity<WorkOrderDtos.WorkOrderResponse> complete(@PathVariable Long id,
                                                                   @RequestBody(required = false)
                                                                   WorkOrderDtos.StatusChangeRequest request) {
        return ResponseEntity.ok(workOrderService.complete(id, request == null ? null : request.notes()));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('WORK_ORDER_WRITE')")
    public ResponseEntity<WorkOrderDtos.WorkOrderResponse> cancel(@PathVariable Long id,
                                                                 @RequestBody(required = false)
                                                                 WorkOrderDtos.StatusChangeRequest request) {
        return ResponseEntity.ok(workOrderService.cancel(id, request == null ? null : request.notes()));
    }

    @PostMapping("/{id}/production")
    @PreAuthorize("hasAuthority('WORK_ORDER_WRITE')")
    public ResponseEntity<WorkOrderDtos.ProgressResponse> recordProduction(
            @PathVariable Long id, @Valid @RequestBody WorkOrderDtos.ProductionRecordRequest request) {
        return ResponseEntity.ok(workOrderService.recordProduction(id, request, ProductionSource.MANUAL));
    }

    @PostMapping("/{id}/materials")
    @PreAuthorize("hasAuthority('WORK_ORDER_WRITE')")
    public ResponseEntity<WorkOrderDtos.MaterialResponse> allocateMaterial(
            @PathVariable Long id, @Valid @RequestBody WorkOrderDtos.AllocationRequest request) {
        return ResponseEntity.ok(workOrderService.allocateMaterial(id, request));
    }

    @DeleteMapping("/{id}/materials/{materialId}")
    @PreAuthorize("hasAuthority('WORK_ORDER_WRITE')")
    public ResponseEntity<ApiMessage> removeMaterial(@PathVariable Long id, @PathVariable Long materialId) {
        workOrderService.removeMaterial(id, materialId);
        return ResponseEntity.ok(new ApiMessage("Material allocation removed"));
    }

    @PostMapping("/{id}/materials/consume")
    @PreAuthorize("hasAuthority('WORK_ORDER_WRITE')")
    public ResponseEntity<WorkOrderDtos.ProgressResponse> consumeMaterial(
            @PathVariable Long id, @Valid @RequestBody WorkOrderDtos.ConsumeMaterialRequest request) {
        return ResponseEntity.ok(workOrderService.consumeMaterial(id, request));
    }
}
