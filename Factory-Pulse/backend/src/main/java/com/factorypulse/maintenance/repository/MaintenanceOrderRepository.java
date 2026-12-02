package com.factorypulse.maintenance.repository;

import com.factorypulse.common.enums.MaintenanceStatus;
import com.factorypulse.maintenance.entity.MaintenanceOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MaintenanceOrderRepository extends JpaRepository<MaintenanceOrder, Long> {

    Optional<MaintenanceOrder> findByOrderNumberIgnoreCase(String number);

    boolean existsByOrderNumberIgnoreCase(String number);

    List<MaintenanceOrder> findByMachineIdOrderByScheduledDateDesc(Long machineId);

    List<MaintenanceOrder> findByStatus(MaintenanceStatus status);

    long countByStatus(MaintenanceStatus status);

    long countByStatusIn(List<MaintenanceStatus> statuses);

    List<MaintenanceOrder> findByScheduledDateLessThanEqualAndStatusIn(LocalDate date, List<MaintenanceStatus> statuses);

    List<MaintenanceOrder> findByStatusAndScheduledDateBetween(MaintenanceStatus status, LocalDate from, LocalDate to);

    @Query("select coalesce(sum(m.downtimeMinutes),0) from MaintenanceOrder m where m.completedAt between :from and :to")
    Long sumDowntimeMinutesBetween(@Param("from") Instant from, @Param("to") Instant to);

    @Query("""
            select m from MaintenanceOrder m
            where (:search = '' or lower(m.orderNumber) like lower(concat('%', :search, '%'))
                   or lower(m.machine.name) like lower(concat('%', :search, '%')))
              and (:status is null or m.status = :status)
              and (:machineId is null or m.machine.id = :machineId)
              and (:type is null or m.type = :type)
            """)
    Page<MaintenanceOrder> filter(@Param("search") String search,
                                  @Param("status") MaintenanceStatus status,
                                  @Param("machineId") Long machineId,
                                  @Param("type") com.factorypulse.common.enums.MaintenanceType type,
                                  Pageable pageable);
}
