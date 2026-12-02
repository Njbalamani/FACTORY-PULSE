package com.factorypulse.production.repository;

import com.factorypulse.common.enums.PlanStatus;
import com.factorypulse.production.entity.ProductionPlan;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ProductionPlanRepository extends JpaRepository<ProductionPlan, Long> {

    Optional<ProductionPlan> findByPlanCodeIgnoreCase(String code);

    boolean existsByPlanCodeIgnoreCase(String code);

    long countByStatus(PlanStatus status);

    List<ProductionPlan> findByStatus(PlanStatus status);

    @Query("""
            select p from ProductionPlan p
            where (:search = '' or lower(p.planCode) like lower(concat('%', :search, '%'))
                   or lower(p.name) like lower(concat('%', :search, '%'))
                   or lower(p.product.name) like lower(concat('%', :search, '%')))
              and (:status is null or p.status = :status)
              and (:lineId is null or p.productionLine.id = :lineId)
            """)
    Page<ProductionPlan> filter(@Param("search") String search,
                                @Param("status") PlanStatus status,
                                @Param("lineId") Long lineId,
                                Pageable pageable);

    @Query("""
            select p from ProductionPlan p
            where p.status <> com.factorypulse.common.enums.PlanStatus.CANCELLED
              and p.startDate <= :to and p.endDate >= :from
            """)
    List<ProductionPlan> findActiveBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);
}
