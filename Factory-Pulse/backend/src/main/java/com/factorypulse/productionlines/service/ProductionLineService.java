package com.factorypulse.productionlines.service;

import com.factorypulse.common.dto.PageResponse;
import com.factorypulse.productionlines.dto.LineDtos;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;

public interface ProductionLineService {

    PageResponse<LineDtos.LineResponse> search(String search, Pageable pageable);

    LineDtos.LineResponse get(Long id);

    LineDtos.LineResponse create(LineDtos.LineRequest request);

    LineDtos.LineResponse update(Long id, LineDtos.LineRequest request);

    void delete(Long id);

    LineDtos.LiveLineResponse live(Long id);

    List<LineDtos.LiveLineResponse> allLive();

    List<LineDtos.ProductionLogResponse> logs(Long lineId, LocalDate date);

    List<LineDtos.ProductionLogResponse> recentLogs();
}
