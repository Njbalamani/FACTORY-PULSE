package com.factorypulse.quality.repository;

import com.factorypulse.quality.entity.InspectionResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InspectionResultRepository extends JpaRepository<InspectionResult, Long> {

    List<InspectionResult> findByInspectionId(Long inspectionId);

    long countByInspectionIdAndPassedFalse(Long inspectionId);
}
