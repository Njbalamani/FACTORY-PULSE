package com.factorypulse.production.repository;

import com.factorypulse.production.entity.ProductionSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface ProductionScheduleRepository extends JpaRepository<ProductionSchedule, Long> {

    List<ProductionSchedule> findByProductionPlanIdOrderByScheduleDateAscShiftStartTimeAsc(Long planId);

    List<ProductionSchedule> findByScheduleDateBetweenOrderByScheduleDateAsc(LocalDate from, LocalDate to);

    List<ProductionSchedule> findByProductionLineIdAndScheduleDate(Long lineId, LocalDate date);

    boolean existsByProductionPlanIdAndShiftIdAndScheduleDate(Long planId, Long shiftId, LocalDate date);

    @Query("""
            select coalesce(sum(s.plannedQuantity), 0) from ProductionSchedule s
            where s.scheduleDate between :from and :to
            """)
    java.math.BigDecimal sumPlannedBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("""
            select coalesce(sum(s.completedQuantity), 0) from ProductionSchedule s
            where s.scheduleDate between :from and :to
            """)
    java.math.BigDecimal sumCompletedBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("""
            select s.scheduleDate, coalesce(sum(s.plannedQuantity),0), coalesce(sum(s.completedQuantity),0)
            from ProductionSchedule s
            where s.scheduleDate between :from and :to
            group by s.scheduleDate order by s.scheduleDate
            """)
    List<Object[]> dailyPlanVsActual(@Param("from") LocalDate from, @Param("to") LocalDate to);

    long countByStatus(com.factorypulse.common.enums.ScheduleStatus status);
}
