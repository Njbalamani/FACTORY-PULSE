package com.factorypulse.employees.service;

import com.factorypulse.common.dto.PageResponse;
import com.factorypulse.common.enums.EmployeeStatus;
import com.factorypulse.employees.dto.EmployeeDtos;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface EmployeeService {

    PageResponse<EmployeeDtos.EmployeeResponse> search(String search, Long departmentId, EmployeeStatus status,
                                                        Pageable pageable);

    EmployeeDtos.EmployeeResponse get(Long id);

    EmployeeDtos.EmployeeResponse create(EmployeeDtos.EmployeeRequest request);

    EmployeeDtos.EmployeeResponse update(Long id, EmployeeDtos.EmployeeRequest request);

    void delete(Long id);

    List<EmployeeDtos.DepartmentResponse> departments();

    EmployeeDtos.DepartmentResponse createDepartment(EmployeeDtos.DepartmentRequest request);

    EmployeeDtos.DepartmentResponse updateDepartment(Long id, EmployeeDtos.DepartmentRequest request);

    void deleteDepartment(Long id);
}
