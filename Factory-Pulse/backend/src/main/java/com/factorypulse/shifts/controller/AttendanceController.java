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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/attendance")
@Tag(name = "Attendance")
public class AttendanceController {

    private final ShiftService shiftService;

    public AttendanceController(ShiftService shiftService) {
        this.shiftService = shiftService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('ATTENDANCE_READ')")
    public ResponseEntity<PageResponse<ShiftDtos.AttendanceResponse>> list(
            @RequestParam(required = false) Long employeeId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @PageableDefault(size = 30, sort = "attendanceDate") Pageable pageable) {
        return ResponseEntity.ok(shiftService.attendance(employeeId, from, to, pageable));
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAuthority('ATTENDANCE_READ')")
    public ResponseEntity<Map<String, Long>> summary(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(shiftService.attendanceSummary(from, to));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('ATTENDANCE_WRITE')")
    public ResponseEntity<ShiftDtos.AttendanceResponse> record(
            @Valid @RequestBody ShiftDtos.AttendanceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(shiftService.recordAttendance(request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ATTENDANCE_WRITE')")
    public ResponseEntity<ApiMessage> delete(@PathVariable Long id) {
        shiftService.deleteAttendance(id);
        return ResponseEntity.ok(new ApiMessage("Attendance record deleted"));
    }
}
