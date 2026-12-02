package com.factorypulse.workorders.service;

import com.factorypulse.common.dto.PageResponse;
import com.factorypulse.common.enums.Priority;
import com.factorypulse.common.enums.ProductionSource;
import com.factorypulse.common.enums.WorkOrderStatus;
import com.factorypulse.workorders.dto.WorkOrderDtos;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;

public interface WorkOrderService {

    PageResponse<WorkOrderDtos.WorkOrderResponse> search(String search, WorkOrderStatus status, Long lineId,
                                                         Priority priority, LocalDate from, LocalDate to,
                                                         Pageable pageable);

    WorkOrderDtos.WorkOrderResponse get(Long id);

    WorkOrderDtos.WorkOrderResponse create(WorkOrderDtos.CreateRequest request);

    WorkOrderDtos.WorkOrderResponse update(Long id, WorkOrderDtos.UpdateRequest request);

    void delete(Long id);

    WorkOrderDtos.WorkOrderResponse start(Long id);

    WorkOrderDtos.WorkOrderResponse hold(Long id, String notes);

    WorkOrderDtos.WorkOrderResponse resume(Long id);

    WorkOrderDtos.WorkOrderResponse complete(Long id, String notes);

    WorkOrderDtos.WorkOrderResponse cancel(Long id, String notes);

    WorkOrderDtos.ProgressResponse recordProduction(Long id, WorkOrderDtos.ProductionRecordRequest request,
                                                    ProductionSource source);

    WorkOrderDtos.MaterialResponse allocateMaterial(Long id, WorkOrderDtos.AllocationRequest request);

    void removeMaterial(Long id, Long materialId);

    WorkOrderDtos.ProgressResponse consumeMaterial(Long id, WorkOrderDtos.ConsumeMaterialRequest request);

    WorkOrderDtos.ProgressResponse progress(Long id);
}
