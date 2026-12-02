package com.factorypulse.shifts.controller;

import com.factorypulse.common.dto.ApiMessage;
import com.factorypulse.shifts.dto.ShiftDtos;
import com.factorypulse.shifts.service.ShiftService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/shifts")
@Tag(name = "Shifts")
public class ShiftController {

    private final ShiftService shiftService;

    public ShiftController(ShiftService shiftService) {
        this.shiftService = shiftService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SHIFT_READ')")
    public ResponseEntity<List<ShiftDtos.ShiftResponse>> list() {
        return ResponseEntity.ok(shiftService.shifts());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SHIFT_WRITE')")
    public ResponseEntity<ShiftDtos.ShiftResponse> create(@Valid @RequestBody ShiftDtos.ShiftRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(shiftService.createShift(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('SHIFT_WRITE')")
    public ResponseEntity<ShiftDtos.ShiftResponse> update(@PathVariable Long id,
                                                          @Valid @RequestBody ShiftDtos.ShiftRequest request) {
        return ResponseEntity.ok(shiftService.updateShift(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('SHIFT_WRITE')")
    public ResponseEntity<ApiMessage> delete(@PathVariable Long id) {
        shiftService.deleteShift(id);
        return ResponseEntity.ok(new ApiMessage("Shift deactivated"));
    }
}
