package com.factorypulse.machines.controller;

import com.factorypulse.common.dto.ApiMessage;
import com.factorypulse.common.dto.PageResponse;
import com.factorypulse.common.enums.MachineStatus;
import com.factorypulse.machines.dto.MachineDtos;
import com.factorypulse.machines.service.MachineService;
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
@RequestMapping("/api/machines")
@Tag(name = "Machines")
public class MachineController {

    private final MachineService machineService;

    public MachineController(MachineService machineService) {
        this.machineService = machineService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('MACHINE_READ')")
    public ResponseEntity<PageResponse<MachineDtos.MachineResponse>> list(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(required = false) Long lineId,
            @RequestParam(required = false) MachineStatus status,
            @PageableDefault(size = 20, sort = "code") Pageable pageable) {
        return ResponseEntity.ok(machineService.search(search, lineId, status, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('MACHINE_READ')")
    public ResponseEntity<MachineDtos.MachineResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(machineService.get(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('MACHINE_WRITE')")
    public ResponseEntity<MachineDtos.MachineResponse> create(
            @Valid @RequestBody MachineDtos.MachineRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(machineService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('MACHINE_WRITE')")
    public ResponseEntity<MachineDtos.MachineResponse> update(
            @PathVariable Long id, @Valid @RequestBody MachineDtos.MachineRequest request) {
        return ResponseEntity.ok(machineService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('MACHINE_WRITE')")
    public ResponseEntity<ApiMessage> delete(@PathVariable Long id) {
        machineService.delete(id);
        return ResponseEntity.ok(new ApiMessage("Machine set offline"));
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAuthority('MACHINE_WRITE')")
    public ResponseEntity<MachineDtos.MachineResponse> status(
            @PathVariable Long id, @Valid @RequestBody MachineDtos.MachineStatusRequest request) {
        return ResponseEntity.ok(machineService.changeStatus(id, request));
    }

    @GetMapping("/{id}/downtime")
    @PreAuthorize("hasAuthority('MACHINE_READ')")
    public ResponseEntity<List<MachineDtos.DowntimeResponse>> downtime(@PathVariable Long id) {
        return ResponseEntity.ok(machineService.downtime(id));
    }

    @PostMapping("/{id}/downtime")
    @PreAuthorize("hasAuthority('MACHINE_WRITE')")
    public ResponseEntity<MachineDtos.DowntimeResponse> reportDowntime(
            @PathVariable Long id, @Valid @RequestBody MachineDtos.DowntimeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(machineService.reportDowntime(id, request));
    }

    @PostMapping("/downtime/{downtimeId}/end")
    @PreAuthorize("hasAuthority('MACHINE_WRITE')")
    public ResponseEntity<MachineDtos.DowntimeResponse> endDowntime(@PathVariable Long downtimeId) {
        return ResponseEntity.ok(machineService.endDowntime(downtimeId));
    }
}
