package com.factorypulse.productionlines.repository;

import com.factorypulse.productionlines.entity.ProductionLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public interface ProductionLogRepository extends JpaRepository<ProductionLog, Long> {

    List<ProductionLog> findTop20ByOrderByRecordedAtDesc();

    List<ProductionLog> findByProductionLineIdAndProductionDateOrderByRecordedAtDesc(Long lineId, LocalDate date);

    List<ProductionLog> findByWorkOrderIdOrderByRecordedAtDesc(Long workOrderId);

    List<ProductionLog> findByRecordedAtAfter(Instant after);

    @Query("""
            select coalesce(sum(p.quantityProduced),0) from ProductionLog p
            where p.productionDate between :from and :to
            """)
    BigDecimal sumProducedBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("""
            select coalesce(sum(p.quantityRejected),0) from ProductionLog p
            where p.productionDate between :from and :to
            """)
    BigDecimal sumRejectedBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("""
            select p.productionDate, coalesce(sum(p.quantityProduced),0), coalesce(sum(p.quantityRejected),0)
            from ProductionLog p
            where p.productionDate between :from and :to
            group by p.productionDate order by p.productionDate
            """)
    List<Object[]> dailyProduction(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("""
            select coalesce(s.code,'UNASSIGNED'), coalesce(s.name,'Unassigned'),
                   coalesce(sum(p.quantityProduced),0), coalesce(sum(p.quantityRejected),0)
            from ProductionLog p left join p.shift s
            where p.productionDate between :from and :to
            group by s.code, s.name order by s.code
            """)
    List<Object[]> shiftPerformance(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("""
            select p.productionLine.id, p.productionLine.name,
                   coalesce(sum(p.quantityProduced),0), coalesce(sum(p.quantityRejected),0)
            from ProductionLog p
            where p.productionDate between :from and :to
            group by p.productionLine.id, p.productionLine.name
            """)
    List<Object[]> linePerformance(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("""
            select coalesce(sum(p.quantityProduced),0) from ProductionLog p
            where p.productionLine.id = :lineId and p.productionDate = :date
            """)
    BigDecimal sumProducedByLineAndDate(@Param("lineId") Long lineId, @Param("date") LocalDate date);

    long countBySource(com.factorypulse.common.enums.ProductionSource source);
}
