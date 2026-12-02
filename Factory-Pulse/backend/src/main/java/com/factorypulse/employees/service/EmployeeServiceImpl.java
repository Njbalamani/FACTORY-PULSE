package com.factorypulse.employees.service;

import com.factorypulse.audit.service.AuditService;
import com.factorypulse.common.dto.PageResponse;
import com.factorypulse.common.enums.EmployeeStatus;
import com.factorypulse.common.exception.BusinessException;
import com.factorypulse.common.exception.ResourceNotFoundException;
import com.factorypulse.employees.dto.EmployeeDtos;
import com.factorypulse.employees.entity.Department;
import com.factorypulse.employees.entity.Employee;
import com.factorypulse.employees.repository.DepartmentRepository;
import com.factorypulse.employees.repository.EmployeeRepository;
import com.factorypulse.shifts.repository.ShiftRepository;
import com.factorypulse.users.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class EmployeeServiceImpl implements EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final ShiftRepository shiftRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public EmployeeServiceImpl(EmployeeRepository employeeRepository, DepartmentRepository departmentRepository,
                               ShiftRepository shiftRepository, UserRepository userRepository,
                               AuditService auditService) {
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.shiftRepository = shiftRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<EmployeeDtos.EmployeeResponse> search(String search, Long departmentId,
                                                               EmployeeStatus status, Pageable pageable) {
        Page<Employee> page;
        if ((search == null || search.isBlank()) && (departmentId != null || status != null)) {
            page = employeeRepository.filter(departmentId, status, pageable);
        } else {
            page = employeeRepository.search(search == null ? "" : search.trim(), pageable);
        }
        return PageResponse.from(page, EmployeeDtos.EmployeeResponse::from);
    }

    @Override
    @Transactional(readOnly = true)
    public EmployeeDtos.EmployeeResponse get(Long id) {
        return EmployeeDtos.EmployeeResponse.from(find(id));
    }

    @Override
    @Transactional
    public EmployeeDtos.EmployeeResponse create(EmployeeDtos.EmployeeRequest request) {
        if (employeeRepository.existsByEmployeeCodeIgnoreCase(request.employeeCode())) {
            throw new BusinessException("Employee code already exists");
        }
        if (employeeRepository.existsByEmailIgnoreCase(request.email())) {
            throw new BusinessException("Employee email already exists");
        }
        Employee employee = new Employee();
        apply(employee, request);
        employeeRepository.save(employee);
        auditService.record("EMPLOYEE_CREATE", "Employee", String.valueOf(employee.getId()),
                "Created employee " + employee.getEmployeeCode());
        return EmployeeDtos.EmployeeResponse.from(employee);
    }

    @Override
    @Transactional
    public EmployeeDtos.EmployeeResponse update(Long id, EmployeeDtos.EmployeeRequest request) {
        Employee employee = find(id);
        if (!employee.getEmployeeCode().equalsIgnoreCase(request.employeeCode())
                && employeeRepository.existsByEmployeeCodeIgnoreCase(request.employeeCode())) {
            throw new BusinessException("Employee code already exists");
        }
        if (!employee.getEmail().equalsIgnoreCase(request.email())
                && employeeRepository.existsByEmailIgnoreCase(request.email())) {
            throw new BusinessException("Employee email already exists");
        }
        apply(employee, request);
        employeeRepository.save(employee);
        auditService.record("EMPLOYEE_UPDATE", "Employee", String.valueOf(id),
                "Updated employee " + employee.getEmployeeCode());
        return EmployeeDtos.EmployeeResponse.from(employee);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Employee employee = find(id);
        if (employee.getStatus() == EmployeeStatus.ACTIVE) {
            employee.setStatus(EmployeeStatus.INACTIVE);
            employeeRepository.save(employee);
        }
        auditService.record("EMPLOYEE_DEACTIVATE", "Employee", String.valueOf(id),
                "Deactivated employee " + employee.getEmployeeCode());
    }

    @Override
    @Transactional(readOnly = true)
    public List<EmployeeDtos.DepartmentResponse> departments() {
        return departmentRepository.findAll().stream().map(EmployeeDtos.DepartmentResponse::from).toList();
    }

    @Override
    @Transactional
    public EmployeeDtos.DepartmentResponse createDepartment(EmployeeDtos.DepartmentRequest request) {
        if (departmentRepository.existsByCodeIgnoreCase(request.code())) {
            throw new BusinessException("Department code already exists");
        }
        Department department = new Department();
        applyDepartment(department, request);
        departmentRepository.save(department);
        auditService.record("DEPARTMENT_CREATE", "Department", String.valueOf(department.getId()),
                "Created department " + department.getCode());
        return EmployeeDtos.DepartmentResponse.from(department);
    }

    @Override
    @Transactional
    public EmployeeDtos.DepartmentResponse updateDepartment(Long id, EmployeeDtos.DepartmentRequest request) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department", id));
        if (!department.getCode().equalsIgnoreCase(request.code())
                && departmentRepository.existsByCodeIgnoreCase(request.code())) {
            throw new BusinessException("Department code already exists");
        }
        applyDepartment(department, request);
        departmentRepository.save(department);
        auditService.record("DEPARTMENT_UPDATE", "Department", String.valueOf(id),
                "Updated department " + department.getCode());
        return EmployeeDtos.DepartmentResponse.from(department);
    }

    @Override
    @Transactional
    public void deleteDepartment(Long id) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department", id));
        if (!employeeRepository.findByDepartmentId(id).isEmpty()) {
            throw new BusinessException("Department has employees and cannot be deleted");
        }
        departmentRepository.delete(department);
        auditService.record("DEPARTMENT_DELETE", "Department", String.valueOf(id),
                "Deleted department " + department.getCode());
    }

    private void apply(Employee employee, EmployeeDtos.EmployeeRequest request) {
        employee.setEmployeeCode(request.employeeCode().trim());
        employee.setFirstName(request.firstName().trim());
        employee.setLastName(request.lastName().trim());
        employee.setEmail(request.email().trim().toLowerCase());
        employee.setPhone(request.phone());
        employee.setDesignation(request.designation());
        employee.setHireDate(request.hireDate());
        employee.setStatus(request.status());
        employee.setDepartment(departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department", request.departmentId())));
        employee.setDefaultShift(request.defaultShiftId() == null ? null : shiftRepository.findById(request.defaultShiftId())
                .orElseThrow(() -> new ResourceNotFoundException("Shift", request.defaultShiftId())));
        employee.setUser(request.userId() == null ? null : userRepository.findById(request.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User", request.userId())));
    }

    private void applyDepartment(Department department, EmployeeDtos.DepartmentRequest request) {
        department.setCode(request.code().trim());
        department.setName(request.name().trim());
        department.setDescription(request.description());
        department.setManager(request.managerId() == null ? null : find(request.managerId()));
    }

    private Employee find(Long id) {
        return employeeRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Employee", id));
    }
}
