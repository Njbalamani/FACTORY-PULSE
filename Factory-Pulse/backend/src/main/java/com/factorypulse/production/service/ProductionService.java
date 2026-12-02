package com.factorypulse.production.service;

import com.factorypulse.common.dto.PageResponse;
import com.factorypulse.common.enums.PlanStatus;
import com.factorypulse.production.dto.ProductionDtos;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface ProductionService {

    PageResponse<ProductionDtos.ProductResponse> searchProducts(String search, Pageable pageable);

    List<ProductionDtos.ProductResponse> activeProducts();

    ProductionDtos.ProductResponse getProduct(Long id);

    ProductionDtos.ProductResponse createProduct(ProductionDtos.ProductRequest request);

    ProductionDtos.ProductResponse updateProduct(Long id, ProductionDtos.ProductRequest request);

    void deleteProduct(Long id);

    PageResponse<ProductionDtos.PlanResponse> plans(String search, PlanStatus status, Long lineId, Pageable pageable);

    ProductionDtos.PlanResponse getPlan(Long id);

    ProductionDtos.PlanResponse createPlan(ProductionDtos.PlanRequest request);

    ProductionDtos.PlanResponse updatePlan(Long id, ProductionDtos.PlanRequest request);

    void deletePlan(Long id);

    List<ProductionDtos.ScheduleResponse> schedules(Long planId);

    List<ProductionDtos.ScheduleResponse> generateSchedules(Long planId, List<Long> shiftIds);

    ProductionDtos.ScheduleResponse createSchedule(ProductionDtos.ScheduleRequest request);

    ProductionDtos.ScheduleResponse updateSchedule(Long id, ProductionDtos.ScheduleRequest request);

    void deleteSchedule(Long id);

    ProductionDtos.CapacityResponse capacity(Long lineId, LocalDate date);

    void recordScheduleProgress(Long lineId, LocalDate date, Long shiftId, BigDecimal produced);
}
