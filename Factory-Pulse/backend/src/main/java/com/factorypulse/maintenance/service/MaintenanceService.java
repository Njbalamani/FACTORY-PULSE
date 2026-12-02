package com.factorypulse.maintenance.service;

import com.factorypulse.common.dto.PageResponse;
import com.factorypulse.common.enums.MaintenanceStatus;
import com.factorypulse.common.enums.MaintenanceType;
import com.factorypulse.maintenance.dto.MaintenanceDtos;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface MaintenanceService {

    PageResponse<MaintenanceDtos.MaintenanceResponse> search(String search, MaintenanceStatus status,
                                                             Long machineId, MaintenanceType type,
                                                             Pageable pageable);

    MaintenanceDtos.MaintenanceResponse get(Long id);

    MaintenanceDtos.MaintenanceResponse create(MaintenanceDtos.MaintenanceRequest request);

    MaintenanceDtos.MaintenanceResponse update(Long id, MaintenanceDtos.MaintenanceRequest request);

    MaintenanceDtos.MaintenanceResponse reportBreakdown(MaintenanceDtos.BreakdownRequest request);

    MaintenanceDtos.MaintenanceResponse start(Long id);

    MaintenanceDtos.MaintenanceResponse complete(Long id, MaintenanceDtos.CompleteRequest request);

    MaintenanceDtos.MaintenanceResponse cancel(Long id);

    void delete(Long id);

    List<MaintenanceDtos.MaintenanceResponse> machineHistory(Long machineId);

    MaintenanceDtos.MaintenanceSummary summary();

    int markOverdue();
}
