package com.factorypulse.shifts.repository;

import com.factorypulse.shifts.entity.Shift;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ShiftRepository extends JpaRepository<Shift, Long> {

    Optional<Shift> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    List<Shift> findByActiveTrueOrderByStartTimeAsc();
}
