package com.factorypulse.employees.repository;

import com.factorypulse.employees.entity.Department;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface DepartmentRepository extends JpaRepository<Department, Long> {

    Optional<Department> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    @Query("select d from Department d where lower(d.code) like lower(concat('%', :search, '%')) "
            + "or lower(d.name) like lower(concat('%', :search, '%'))")
    Page<Department> search(@Param("search") String search, Pageable pageable);
}
