package com.factorypulse.shifts.repository;

import com.factorypulse.shifts.entity.Attendance;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    Optional<Attendance> findByEmployeeIdAndAttendanceDate(Long employeeId, LocalDate date);

    List<Attendance> findByAttendanceDate(LocalDate date);

    List<Attendance> findByAttendanceDateBetween(LocalDate from, LocalDate to);

    @Query("""
            select a from Attendance a
            where (:employeeId is null or a.employee.id = :employeeId)
              and (:from is null or a.attendanceDate >= :from)
              and (:to is null or a.attendanceDate <= :to)
            """)
    Page<Attendance> filter(@Param("employeeId") Long employeeId, @Param("from") LocalDate from,
                            @Param("to") LocalDate to, Pageable pageable);

    @Query("""
            select a.status, count(a) from Attendance a
            where a.attendanceDate between :from and :to
            group by a.status
            """)
    List<Object[]> countByStatusBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);
}
