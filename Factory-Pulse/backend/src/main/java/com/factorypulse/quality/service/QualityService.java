package com.factorypulse.quality.service;

import com.factorypulse.common.dto.PageResponse;
import com.factorypulse.common.enums.CorrectiveActionStatus;
import com.factorypulse.common.enums.InspectionStatus;
import com.factorypulse.quality.dto.QualityDtos;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;

public interface QualityService {

    List<QualityDtos.ParameterResponse> parameters(Long productId);

    QualityDtos.ParameterResponse createParameter(QualityDtos.ParameterRequest request);

    QualityDtos.ParameterResponse updateParameter(Long id, QualityDtos.ParameterRequest request);

    void deleteParameter(Long id);

    PageResponse<QualityDtos.InspectionResponse> inspections(String search, InspectionStatus status,
                                                              Long workOrderId, LocalDate from, LocalDate to,
                                                              Pageable pageable);

    QualityDtos.InspectionResponse getInspection(Long id);

    QualityDtos.InspectionResponse schedule(QualityDtos.InspectionRequest request);

    QualityDtos.InspectionResponse recordResult(Long inspectionId, QualityDtos.RecordResultRequest request);

    QualityDtos.InspectionResponse complete(Long inspectionId, QualityDtos.CompleteInspectionRequest request);

    QualityDtos.InspectionResponse cancel(Long inspectionId);

    PageResponse<QualityDtos.CorrectiveActionResponse> correctiveActions(CorrectiveActionStatus status,
                                                                         String search, Pageable pageable);

    QualityDtos.CorrectiveActionResponse createCorrectiveAction(QualityDtos.CorrectiveActionRequest request);

    QualityDtos.CorrectiveActionResponse updateCorrectiveAction(Long id,
                                                                QualityDtos.CorrectiveActionUpdateRequest request);
}
