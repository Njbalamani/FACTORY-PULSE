package com.factorypulse.machines.service;

import com.factorypulse.common.dto.PageResponse;
import com.factorypulse.common.enums.MachineStatus;
import com.factorypulse.machines.dto.MachineDtos;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;

public interface MachineService {

    PageResponse<MachineDtos.MachineResponse> search(String search, Long lineId, MachineStatus status,
                                                     Pageable pageable);

    MachineDtos.MachineResponse get(Long id);

    MachineDtos.MachineResponse create(MachineDtos.MachineRequest request);

    MachineDtos.MachineResponse update(Long id, MachineDtos.MachineRequest request);

    void delete(Long id);

    MachineDtos.MachineResponse changeStatus(Long id, MachineDtos.MachineStatusRequest request);

    List<MachineDtos.DowntimeResponse> downtime(Long machineId);

    MachineDtos.DowntimeResponse reportDowntime(Long machineId, MachineDtos.DowntimeRequest request);

    MachineDtos.DowntimeResponse endDowntime(Long downtimeId);

    long downtimeMinutes(Long machineId, Instant from, Instant to);
}
