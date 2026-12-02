package com.factorypulse.machines.repository;

import com.factorypulse.machines.entity.MachineDowntime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface MachineDowntimeRepository extends JpaRepository<MachineDowntime, Long> {

    List<MachineDowntime> findByMachineIdOrderByStartTimeDesc(Long machineId);

    Optional<MachineDowntime> findFirstByMachineIdAndEndTimeIsNullOrderByStartTimeDesc(Long machineId);

    List<MachineDowntime> findByStartTimeBetween(Instant from, Instant to);

    @Query("""
            select coalesce(sum(d.durationMinutes),0) from MachineDowntime d
            where d.startTime between :from and :to and d.endTime is not null
            """)
    Long sumDowntimeMinutes(@Param("from") Instant from, @Param("to") Instant to);

    @Query("""
            select d.machine.id, d.machine.name, coalesce(sum(d.durationMinutes),0)
            from MachineDowntime d
            where d.startTime between :from and :to and d.endTime is not null
            group by d.machine.id, d.machine.name
            order by sum(d.durationMinutes) desc
            """)
    List<Object[]> downtimeByMachine(@Param("from") Instant from, @Param("to") Instant to);

    @Query("""
            select d.category, coalesce(sum(d.durationMinutes),0)
            from MachineDowntime d
            where d.startTime between :from and :to and d.endTime is not null
            group by d.category
            """)
    List<Object[]> downtimeByCategory(@Param("from") Instant from, @Param("to") Instant to);
}
