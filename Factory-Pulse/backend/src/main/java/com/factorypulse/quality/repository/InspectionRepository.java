package com.factorypulse.quality.repository;

import com.factorypulse.common.enums.InspectionStatus;
import com.factorypulse.quality.entity.Inspection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface InspectionRepository extends JpaRepository<Inspection, Long> {

    Optional<Inspection> findByInspectionNumberIgnoreCase(String number);

    boolean existsByInspectionNumberIgnoreCase(String number);

    List<Inspection> findByStatus(InspectionStatus status);

    long countByStatus(InspectionStatus status);

    List<Inspection> findByScheduledDateBetweenOrderByScheduledDateAsc(LocalDate from, LocalDate to);

    List<Inspection> findByStatusAndScheduledDateLessThanEqual(InspectionStatus status, LocalDate date);

    @Query("""
            select coalesce(sum(i.rejectedQuantity),0) from Inspection i
            where i.scheduledDate between :from and :to
            """)
    BigDecimal sumRejectedBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("""
            select i.status, count(i) from Inspection i
            where i.scheduledDate between :from and :to
            group by i.status
            """)
    List<Object[]> countByStatusBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("""
            select i.defectCategory, count(i), coalesce(sum(i.rejectedQuantity),0)
            from Inspection i
            where i.status = com.factorypulse.common.enums.InspectionStatus.FAILED
              and i.defectCategory is not null
              and i.scheduledDate between :from and :to
            group by i.defectCategory
            order by count(i) desc
            """)
    List<Object[]> defectBreakdown(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("""
            select i from Inspection i
            where (:search = '' or lower(i.inspectionNumber) like lower(concat('%', :search, '%'))
                   or lower(i.product.name) like lower(concat('%', :search, '%')))
              and (:status is null or i.status = :status)
              and (:workOrderId is null or i.workOrder.id = :workOrderId)
              and (:from is null or i.scheduledDate >= :from)
              and (:to is null or i.scheduledDate <= :to)
            """)
    Page<Inspection> filter(@Param("search") String search,
                            @Param("status") InspectionStatus status,
                            @Param("workOrderId") Long workOrderId,
                            @Param("from") LocalDate from,
                            @Param("to") LocalDate to,
                            Pageable pageable);
}
