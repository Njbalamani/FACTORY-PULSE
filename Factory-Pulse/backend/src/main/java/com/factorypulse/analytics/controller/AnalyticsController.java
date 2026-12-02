package com.factorypulse.analytics.controller;

import com.factorypulse.analytics.dto.AnalyticsDtos;
import com.factorypulse.analytics.service.AnalyticsService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api/analytics")
@Tag(name = "Analytics")
@PreAuthorize("hasAuthority('ANALYTICS_READ')")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<AnalyticsDtos.DashboardResponse> dashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(analyticsService.dashboard(from, to));
    }

    @GetMapping("/quality")
    public ResponseEntity<AnalyticsDtos.QualityReport> quality(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(analyticsService.qualityReport(from, to));
    }

    @GetMapping("/machines")
    public ResponseEntity<List<AnalyticsDtos.MachineUtilizationRow>> machines(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(analyticsService.machineUtilization(from, to));
    }

    @GetMapping("/shifts")
    public ResponseEntity<List<AnalyticsDtos.ShiftPerformanceRow>> shifts(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(analyticsService.shiftPerformance(from, to));
    }

    @GetMapping("/materials")
    public ResponseEntity<List<AnalyticsDtos.InventoryConsumptionRow>> materials(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(analyticsService.materialConsumption(from, to));
    }

    @GetMapping("/monthly")
    public ResponseEntity<AnalyticsDtos.MonthlyReport> monthly(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month) {
        YearMonth now = YearMonth.now();
        return ResponseEntity.ok(analyticsService.monthlyReport(
                year == null ? now.getYear() : year,
                month == null ? now.getMonthValue() : month));
    }
}
