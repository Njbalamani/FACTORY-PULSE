package com.factorypulse.quality.controller;

import com.factorypulse.common.dto.PageResponse;
import com.factorypulse.common.enums.CorrectiveActionStatus;
import com.factorypulse.quality.dto.QualityDtos;
import com.factorypulse.quality.service.QualityService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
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

@RestController
@RequestMapping("/api/corrective-actions")
@Tag(name = "Corrective Actions")
public class CorrectiveActionController {

    private final QualityService qualityService;

    public CorrectiveActionController(QualityService qualityService) {
        this.qualityService = qualityService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('QUALITY_READ')")
    public ResponseEntity<PageResponse<QualityDtos.CorrectiveActionResponse>> list(
            @RequestParam(required = false) CorrectiveActionStatus status,
            @RequestParam(defaultValue = "") String search,
            @PageableDefault(size = 20, sort = "dueDate") Pageable pageable) {
        return ResponseEntity.ok(qualityService.correctiveActions(status, search, pageable));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('QUALITY_WRITE')")
    public ResponseEntity<QualityDtos.CorrectiveActionResponse> create(
            @Valid @RequestBody QualityDtos.CorrectiveActionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(qualityService.createCorrectiveAction(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('QUALITY_WRITE')")
    public ResponseEntity<QualityDtos.CorrectiveActionResponse> update(
            @PathVariable Long id, @Valid @RequestBody QualityDtos.CorrectiveActionUpdateRequest request) {
        return ResponseEntity.ok(qualityService.updateCorrectiveAction(id, request));
    }
}
