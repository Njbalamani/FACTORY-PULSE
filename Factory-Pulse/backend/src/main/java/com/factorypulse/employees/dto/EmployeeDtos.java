package com.factorypulse.employees.dto;

import com.factorypulse.common.enums.EmployeeStatus;
import com.factorypulse.employees.entity.Department;
import com.factorypulse.employees.entity.Employee;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public final class EmployeeDtos {

    private EmployeeDtos() {
    }

    public record DepartmentResponse(
            Long id,
            String code,
            String name,
            String description,
            Long managerId,
            String managerName
    ) {
        public static DepartmentResponse from(Department department) {
            return new DepartmentResponse(department.getId(), department.getCode(), department.getName(),
                    department.getDescription(),
                    department.getManager() == null ? null : department.getManager().getId(),
                    department.getManager() == null ? null : department.getManager().getFullName());
        }
    }

    public record DepartmentRequest(
            @NotBlank @Size(max = 30) String code,
            @NotBlank @Size(max = 120) String name,
            @Size(max = 500) String description,
            Long managerId
    ) {
    }

    public record EmployeeResponse(
            Long id,
            String employeeCode,
            String firstName,
            String lastName,
            String fullName,
            String email,
            String phone,
            String designation,
            Long departmentId,
            String departmentName,
            Long defaultShiftId,
            String defaultShiftName,
            Long userId,
            String username,
            LocalDate hireDate,
            EmployeeStatus status
    ) {
        public static EmployeeResponse from(Employee employee) {
            return new EmployeeResponse(employee.getId(), employee.getEmployeeCode(), employee.getFirstName(),
                    employee.getLastName(), employee.getFullName(), employee.getEmail(), employee.getPhone(),
                    employee.getDesignation(),
                    employee.getDepartment() == null ? null : employee.getDepartment().getId(),
                    employee.getDepartment() == null ? null : employee.getDepartment().getName(),
                    employee.getDefaultShift() == null ? null : employee.getDefaultShift().getId(),
                    employee.getDefaultShift() == null ? null : employee.getDefaultShift().getName(),
                    employee.getUser() == null ? null : employee.getUser().getId(),
                    employee.getUser() == null ? null : employee.getUser().getUsername(),
                    employee.getHireDate(), employee.getStatus());
        }
    }

    public record EmployeeRequest(
            @NotBlank @Size(max = 30) String employeeCode,
            @NotBlank @Size(max = 80) String firstName,
            @NotBlank @Size(max = 80) String lastName,
            @NotBlank @Email @Size(max = 160) String email,
            @Size(max = 30) String phone,
            @Size(max = 100) String designation,
            @NotNull Long departmentId,
            Long defaultShiftId,
            Long userId,
            @NotNull LocalDate hireDate,
            @NotNull EmployeeStatus status
    ) {
    }
}
