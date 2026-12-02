package com.factorypulse.analytics.service;

import com.factorypulse.analytics.dto.AnalyticsDtos;

import java.time.LocalDate;
import java.util.List;

public interface AnalyticsService {

    AnalyticsDtos.DashboardResponse dashboard(LocalDate from, LocalDate to);

    AnalyticsDtos.QualityReport qualityReport(LocalDate from, LocalDate to);

    List<AnalyticsDtos.MachineUtilizationRow> machineUtilization(LocalDate from, LocalDate to);

    List<AnalyticsDtos.ShiftPerformanceRow> shiftPerformance(LocalDate from, LocalDate to);

    List<AnalyticsDtos.InventoryConsumptionRow> materialConsumption(LocalDate from, LocalDate to);

    AnalyticsDtos.MonthlyReport monthlyReport(int year, int month);
}
