package com.factorypulse.employees.repository;

import com.factorypulse.common.enums.EmployeeStatus;
import com.factorypulse.employees.entity.Employee;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    Optional<Employee> findByEmployeeCodeIgnoreCase(String code);

    boolean existsByEmployeeCodeIgnoreCase(String code);

    boolean existsByEmailIgnoreCase(String email);

    List<Employee> findByDepartmentId(Long departmentId);

    List<Employee> findByStatus(EmployeeStatus status);

    long countByStatus(EmployeeStatus status);

    @Query("""
            select e from Employee e
            where lower(e.employeeCode) like lower(concat('%', :search, '%'))
               or lower(concat(e.firstName, ' ', e.lastName)) like lower(concat('%', :search, '%'))
               or lower(e.email) like lower(concat('%', :search, '%'))
               or lower(coalesce(e.designation, '')) like lower(concat('%', :search, '%'))
            """)
    Page<Employee> search(@Param("search") String search, Pageable pageable);

    @Query("""
            select e from Employee e
            where (:departmentId is null or e.department.id = :departmentId)
              and (:status is null or e.status = :status)
            """)
    Page<Employee> filter(@Param("departmentId") Long departmentId,
                          @Param("status") EmployeeStatus status,
                          Pageable pageable);
}
