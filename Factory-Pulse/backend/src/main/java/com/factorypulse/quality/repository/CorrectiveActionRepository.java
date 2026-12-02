package com.factorypulse.quality.repository;

import com.factorypulse.common.enums.CorrectiveActionStatus;
import com.factorypulse.quality.entity.CorrectiveAction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface CorrectiveActionRepository extends JpaRepository<CorrectiveAction, Long> {

    List<CorrectiveAction> findByInspectionId(Long inspectionId);

    Page<CorrectiveAction> findByStatus(CorrectiveActionStatus status, Pageable pageable);

    long countByStatus(CorrectiveActionStatus status);

    long countByStatusNot(CorrectiveActionStatus status);

    long countByStatusNotAndDueDateBefore(CorrectiveActionStatus status, LocalDate date);

    @Query("""
            select c from CorrectiveAction c
            where (:status is null or c.status = :status)
              and (:search = '' or lower(c.description) like lower(concat('%', :search, '%')))
            """)
    Page<CorrectiveAction> filter(@Param("status") CorrectiveActionStatus status,
                                  @Param("search") String search,
                                  Pageable pageable);
}
