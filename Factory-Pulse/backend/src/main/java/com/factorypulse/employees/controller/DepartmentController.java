package com.factorypulse.employees.controller;

import com.factorypulse.common.dto.ApiMessage;
import com.factorypulse.employees.dto.EmployeeDtos;
import com.factorypulse.employees.service.EmployeeService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/departments")
@Tag(name = "Departments")
public class DepartmentController {

    private final EmployeeService employeeService;

    public DepartmentController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('DEPARTMENT_READ')")
    public ResponseEntity<List<EmployeeDtos.DepartmentResponse>> list() {
        return ResponseEntity.ok(employeeService.departments());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('DEPARTMENT_WRITE')")
    public ResponseEntity<EmployeeDtos.DepartmentResponse> create(
            @Valid @RequestBody EmployeeDtos.DepartmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(employeeService.createDepartment(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('DEPARTMENT_WRITE')")
    public ResponseEntity<EmployeeDtos.DepartmentResponse> update(
            @PathVariable Long id, @Valid @RequestBody EmployeeDtos.DepartmentRequest request) {
        return ResponseEntity.ok(employeeService.updateDepartment(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('DEPARTMENT_WRITE')")
    public ResponseEntity<ApiMessage> delete(@PathVariable Long id) {
        employeeService.deleteDepartment(id);
        return ResponseEntity.ok(new ApiMessage("Department deleted"));
    }
}
