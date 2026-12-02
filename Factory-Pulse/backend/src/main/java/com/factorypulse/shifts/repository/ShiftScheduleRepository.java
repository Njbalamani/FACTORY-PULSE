package com.factorypulse.shifts.repository;

import com.factorypulse.shifts.entity.ShiftSchedule;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface ShiftScheduleRepository extends JpaRepository<ShiftSchedule, Long> {

    List<ShiftSchedule> findByScheduleDateBetweenOrderByScheduleDateAsc(LocalDate from, LocalDate to);

    List<ShiftSchedule> findByProductionLineIdAndScheduleDate(Long lineId, LocalDate date);

    boolean existsByProductionLineIdAndShiftIdAndScheduleDate(Long lineId, Long shiftId, LocalDate date);

    @Query("""
            select s from ShiftSchedule s
            where (:lineId is null or s.productionLine.id = :lineId)
              and (:from is null or s.scheduleDate >= :from)
              and (:to is null or s.scheduleDate <= :to)
            """)
    Page<ShiftSchedule> filter(@Param("lineId") Long lineId, @Param("from") LocalDate from,
                               @Param("to") LocalDate to, Pageable pageable);
}
