package com.factorypulse.shifts.controller;

import com.factorypulse.common.dto.ApiMessage;
import com.factorypulse.common.dto.PageResponse;
import com.factorypulse.shifts.dto.ShiftDtos;
import com.factorypulse.shifts.service.ShiftService;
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
@RequestMapping("/api/shift-schedules")
@Tag(name = "Shift Scheduling")
public class ShiftScheduleController {

    private final ShiftService shiftService;

    public ShiftScheduleController(ShiftService shiftService) {
        this.shiftService = shiftService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SHIFT_READ')")
    public ResponseEntity<PageResponse<ShiftDtos.ShiftScheduleResponse>> list(
            @RequestParam(required = false) Long lineId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @PageableDefault(size = 30, sort = "scheduleDate") Pageable pageable) {
        return ResponseEntity.ok(shiftService.schedules(lineId, from, to, pageable));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SHIFT_WRITE')")
    public ResponseEntity<ShiftDtos.ShiftScheduleResponse> create(
            @Valid @RequestBody ShiftDtos.ShiftScheduleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(shiftService.createSchedule(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('SHIFT_WRITE')")
    public ResponseEntity<ShiftDtos.ShiftScheduleResponse> update(
            @PathVariable Long id, @Valid @RequestBody ShiftDtos.ShiftScheduleRequest request) {
        return ResponseEntity.ok(shiftService.updateSchedule(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('SHIFT_WRITE')")
    public ResponseEntity<ApiMessage> delete(@PathVariable Long id) {
        shiftService.deleteSchedule(id);
        return ResponseEntity.ok(new ApiMessage("Shift schedule deleted"));
    }
}
