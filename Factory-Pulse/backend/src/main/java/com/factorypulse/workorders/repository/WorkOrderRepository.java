package com.factorypulse.workorders.repository;

import com.factorypulse.common.enums.Priority;
import com.factorypulse.common.enums.WorkOrderStatus;
import com.factorypulse.workorders.entity.WorkOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface WorkOrderRepository extends JpaRepository<WorkOrder, Long> {

    Optional<WorkOrder> findByOrderNumberIgnoreCase(String orderNumber);

    boolean existsByOrderNumberIgnoreCase(String orderNumber);

    List<WorkOrder> findByStatus(WorkOrderStatus status);

    List<WorkOrder> findByStatusIn(List<WorkOrderStatus> statuses);

    long countByStatus(WorkOrderStatus status);

    long countByStatusIn(List<WorkOrderStatus> statuses);

    long countByStatusAndActualEndBetween(WorkOrderStatus status, java.time.Instant from, java.time.Instant to);

    List<WorkOrder> findByProductionLineIdAndStatus(Long lineId, WorkOrderStatus status);

    @Query("""
            select w from WorkOrder w
            where (:search = '' or lower(w.orderNumber) like lower(concat('%', :search, '%'))
                   or lower(w.product.name) like lower(concat('%', :search, '%')))
              and (:status is null or w.status = :status)
              and (:lineId is null or w.productionLine.id = :lineId)
              and (:priority is null or w.priority = :priority)
              and (:from is null or w.plannedStart >= :from)
              and (:to is null or w.plannedEnd <= :to)
            """)
    Page<WorkOrder> filter(@Param("search") String search,
                           @Param("status") WorkOrderStatus status,
                           @Param("lineId") Long lineId,
                           @Param("priority") Priority priority,
                           @Param("from") LocalDate from,
                           @Param("to") LocalDate to,
                           Pageable pageable);

    @Query("select coalesce(sum(w.plannedQuantity),0) from WorkOrder w")
    BigDecimal sumPlanned();

    @Query("select coalesce(sum(w.completedQuantity),0) from WorkOrder w")
    BigDecimal sumCompleted();

    @Query("select coalesce(sum(w.rejectedQuantity),0) from WorkOrder w")
    BigDecimal sumRejected();

    @Query("""
            select coalesce(sum(w.completedQuantity),0) from WorkOrder w
            where w.actualEnd between :from and :to
            """)
    BigDecimal sumCompletedBetween(@Param("from") java.time.Instant from, @Param("to") java.time.Instant to);

    @Query("""
            select coalesce(sum(w.rejectedQuantity),0) from WorkOrder w
            where w.actualEnd between :from and :to
            """)
    BigDecimal sumRejectedBetween(@Param("from") java.time.Instant from, @Param("to") java.time.Instant to);
}
