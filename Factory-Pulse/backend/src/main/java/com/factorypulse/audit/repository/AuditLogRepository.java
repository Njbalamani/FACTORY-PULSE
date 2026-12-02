package com.factorypulse.audit.repository;

import com.factorypulse.audit.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    @Query("""
            select a from AuditLog a
            where (:search = '' or lower(coalesce(a.username, '')) like lower(concat('%', :search, '%'))
                   or lower(a.action) like lower(concat('%', :search, '%'))
                   or lower(coalesce(a.path, '')) like lower(concat('%', :search, '%')))
              and (:username is null or a.username = :username)
            """)
    Page<AuditLog> filter(@Param("search") String search, @Param("username") String username, Pageable pageable);
}
