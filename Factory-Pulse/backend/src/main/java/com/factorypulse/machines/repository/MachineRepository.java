package com.factorypulse.machines.repository;

import com.factorypulse.common.enums.MachineStatus;
import com.factorypulse.machines.entity.Machine;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MachineRepository extends JpaRepository<Machine, Long> {

    Optional<Machine> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    boolean existsBySerialNumberIgnoreCase(String serialNumber);

    List<Machine> findByProductionLineId(Long lineId);

    long countByStatus(MachineStatus status);

    @Query("""
            select m from Machine m
            where (:search = '' or lower(m.code) like lower(concat('%', :search, '%'))
                   or lower(m.name) like lower(concat('%', :search, '%'))
                   or lower(m.serialNumber) like lower(concat('%', :search, '%')))
              and (:lineId is null or m.productionLine.id = :lineId)
              and (:status is null or m.status = :status)
            """)
    Page<Machine> filter(@Param("search") String search,
                         @Param("lineId") Long lineId,
                         @Param("status") MachineStatus status,
                         Pageable pageable);
}
