package com.factorypulse.workorders.repository;

import com.factorypulse.workorders.entity.WorkOrderMaterial;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WorkOrderMaterialRepository extends JpaRepository<WorkOrderMaterial, Long> {

    List<WorkOrderMaterial> findByWorkOrderId(Long workOrderId);

    Optional<WorkOrderMaterial> findByWorkOrderIdAndMaterialId(Long workOrderId, Long materialId);

    void deleteByWorkOrderId(Long workOrderId);
}
