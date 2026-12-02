package com.factorypulse.quality.controller;

import com.factorypulse.common.dto.ApiMessage;
import com.factorypulse.common.dto.PageResponse;
import com.factorypulse.common.enums.InspectionStatus;
import com.factorypulse.quality.dto.QualityDtos;
import com.factorypulse.quality.service.QualityService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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
@RequestMapping("/api/quality")
@Tag(name = "Quality Management")
public class QualityController {

    private final QualityService qualityService;

    public QualityController(QualityService qualityService) {
        this.qualityService = qualityService;
    }

    @GetMapping("/parameters")
    @PreAuthorize("hasAuthority('QUALITY_READ')")
    public ResponseEntity<List<QualityDtos.ParameterResponse>> parameters(@RequestParam Long productId) {
        return ResponseEntity.ok(qualityService.parameters(productId));
    }

    @PostMapping("/parameters")
    @PreAuthorize("hasAuthority('QUALITY_WRITE')")
    public ResponseEntity<QualityDtos.ParameterResponse> createParameter(
            @Valid @RequestBody QualityDtos.ParameterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(qualityService.createParameter(request));
    }

    @PutMapping("/parameters/{id}")
    @PreAuthorize("hasAuthority('QUALITY_WRITE')")
    public ResponseEntity<QualityDtos.ParameterResponse> updateParameter(
            @PathVariable Long id, @Valid @RequestBody QualityDtos.ParameterRequest request) {
        return ResponseEntity.ok(qualityService.updateParameter(id, request));
    }

    @PutMapping("/parameters/{id}/deactivate")
    @PreAuthorize("hasAuthority('QUALITY_WRITE')")
    public ResponseEntity<ApiMessage> deactivateParameter(@PathVariable Long id) {
        qualityService.deleteParameter(id);
        return ResponseEntity.ok(new ApiMessage("Quality parameter deactivated"));
    }

    @GetMapping("/inspections")
    @PreAuthorize("hasAuthority('QUALITY_READ')")
    public ResponseEntity<PageResponse<QualityDtos.InspectionResponse>> inspections(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(required = false) InspectionStatus status,
            @RequestParam(required = false) Long workOrderId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @PageableDefault(size = 20, sort = "scheduledDate") Pageable pageable) {
        return ResponseEntity.ok(qualityService.inspections(search, status, workOrderId, from, to, pageable));
    }

    @GetMapping("/inspections/{id}")
    @PreAuthorize("hasAuthority('QUALITY_READ')")
    public ResponseEntity<QualityDtos.InspectionResponse> inspection(@PathVariable Long id) {
        return ResponseEntity.ok(qualityService.getInspection(id));
    }

    @PostMapping("/inspections")
    @PreAuthorize("hasAuthority('QUALITY_WRITE')")
    public ResponseEntity<QualityDtos.InspectionResponse> schedule(
            @Valid @RequestBody QualityDtos.InspectionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(qualityService.schedule(request));
    }

    @PostMapping("/inspections/{id}/results")
    @PreAuthorize("hasAuthority('QUALITY_WRITE')")
    public ResponseEntity<QualityDtos.InspectionResponse> recordResult(
            @PathVariable Long id, @Valid @RequestBody QualityDtos.RecordResultRequest request) {
        return ResponseEntity.ok(qualityService.recordResult(id, request));
    }

    @PostMapping("/inspections/{id}/complete")
    @PreAuthorize("hasAuthority('QUALITY_WRITE')")
    public ResponseEntity<QualityDtos.InspectionResponse> complete(
            @PathVariable Long id, @Valid @RequestBody QualityDtos.CompleteInspectionRequest request) {
        return ResponseEntity.ok(qualityService.complete(id, request));
    }

    @PostMapping("/inspections/{id}/cancel")
    @PreAuthorize("hasAuthority('QUALITY_WRITE')")
    public ResponseEntity<QualityDtos.InspectionResponse> cancel(@PathVariable Long id) {
        return ResponseEntity.ok(qualityService.cancel(id));
    }
}
