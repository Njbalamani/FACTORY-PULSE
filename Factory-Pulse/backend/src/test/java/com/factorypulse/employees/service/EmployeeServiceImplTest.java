package com.factorypulse.employees.service;

import com.factorypulse.audit.service.AuditService;
import com.factorypulse.common.enums.EmployeeStatus;
import com.factorypulse.common.exception.BusinessException;
import com.factorypulse.common.exception.ResourceNotFoundException;
import com.factorypulse.employees.dto.EmployeeDtos;
import com.factorypulse.employees.entity.Department;
import com.factorypulse.employees.entity.Employee;
import com.factorypulse.employees.repository.DepartmentRepository;
import com.factorypulse.employees.repository.EmployeeRepository;
import com.factorypulse.shifts.entity.Shift;
import com.factorypulse.shifts.repository.ShiftRepository;
import com.factorypulse.users.entity.User;
import com.factorypulse.users.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceImplTest {

    @Mock private EmployeeRepository employeeRepository;
    @Mock private DepartmentRepository departmentRepository;
    @Mock private ShiftRepository shiftRepository;
    @Mock private UserRepository userRepository;
    @Mock private AuditService auditService;

    @InjectMocks private EmployeeServiceImpl service;

    private final Pageable pageable = PageRequest.of(0, 10);
    private Department department;
    private Shift shift;
    private User user;
    private Employee employee;
    private Employee manager;

    @BeforeEach
    void setUp() {
        department = new Department();
        department.setId(4L);
        department.setCode("PROD");
        department.setName("Production");

        shift = new Shift();
        shift.setId(5L);
        shift.setCode("MORNING");
        shift.setName("Morning");

        user = new User();
        user.setId(6L);
        user.setUsername("ann");

        employee = new Employee();
        employee.setId(1L);
        employee.setEmployeeCode("E1");
        employee.setFirstName("Ann");
        employee.setLastName("Lee");
        employee.setEmail("ann@example.com");
        employee.setDepartment(department);
        employee.setHireDate(LocalDate.now());
        employee.setStatus(EmployeeStatus.ACTIVE);

        manager = new Employee();
        manager.setId(7L);
        manager.setEmployeeCode("E7");
        manager.setFirstName("Max");
        manager.setLastName("Boss");
    }

    private EmployeeDtos.EmployeeRequest employeeRequest(String code, String email, Long shiftId, Long userId) {
        return new EmployeeDtos.EmployeeRequest(code, "Ann", "Lee", email, "555", "Operator", 4L, shiftId, userId,
                LocalDate.now(), EmployeeStatus.ACTIVE);
    }

    private EmployeeDtos.DepartmentRequest departmentRequest(String code, Long managerId) {
        return new EmployeeDtos.DepartmentRequest(code, "Production", "desc", managerId);
    }

    @Test
    void searchUsesFilterWhenOnlyFiltersProvided() {
        when(employeeRepository.filter(4L, EmployeeStatus.ACTIVE, pageable))
                .thenReturn(new PageImpl<>(List.of(employee), pageable, 1));

        EmployeeDtos.EmployeeResponse response = service.search(null, 4L, EmployeeStatus.ACTIVE, pageable)
                .content().get(0);

        assertThat(response.employeeCode()).isEqualTo("E1");
    }

    @Test
    void searchUsesSearchTerm() {
        when(employeeRepository.search("ann", pageable))
                .thenReturn(new PageImpl<>(List.of(employee), pageable, 1));

        assertThat(service.search(" ann ", null, null, pageable).content()).hasSize(1);
    }

    @Test
    void getRejectsMissing() {
        when(employeeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(99L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createRejectsDuplicateCode() {
        when(employeeRepository.existsByEmployeeCodeIgnoreCase("E1")).thenReturn(true);

        assertThatThrownBy(() -> service.create(employeeRequest("E1", "x@example.com", null, null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("code already exists");
    }

    @Test
    void createRejectsDuplicateEmail() {
        when(employeeRepository.existsByEmployeeCodeIgnoreCase("E1")).thenReturn(false);
        when(employeeRepository.existsByEmailIgnoreCase("x@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.create(employeeRequest("E1", "x@example.com", null, null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("email already exists");
    }

    @Test
    void createPersistsNormalizedEmployee() {
        when(employeeRepository.existsByEmployeeCodeIgnoreCase(" E1 ")).thenReturn(false);
        when(employeeRepository.existsByEmailIgnoreCase("X@Example.com")).thenReturn(false);
        when(departmentRepository.findById(4L)).thenReturn(Optional.of(department));
        when(shiftRepository.findById(5L)).thenReturn(Optional.of(shift));
        when(userRepository.findById(6L)).thenReturn(Optional.of(user));
        when(employeeRepository.save(any(Employee.class))).thenAnswer(inv -> {
            Employee saved = inv.getArgument(0);
            saved.setId(2L);
            return saved;
        });

        EmployeeDtos.EmployeeResponse response = service.create(
                employeeRequest(" E1 ", "X@Example.com", 5L, 6L));

        assertThat(response.id()).isEqualTo(2L);
        assertThat(response.employeeCode()).isEqualTo("E1");
        assertThat(response.email()).isEqualTo("x@example.com");
        assertThat(response.departmentId()).isEqualTo(4L);
        assertThat(response.defaultShiftId()).isEqualTo(5L);
        assertThat(response.userId()).isEqualTo(6L);
    }

    @Test
    void createRejectsMissingDepartment() {
        when(employeeRepository.existsByEmployeeCodeIgnoreCase("E1")).thenReturn(false);
        when(employeeRepository.existsByEmailIgnoreCase("x@example.com")).thenReturn(false);
        when(departmentRepository.findById(4L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(employeeRequest("E1", "x@example.com", null, null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateRejectsDuplicateCodeChange() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(employeeRepository.existsByEmployeeCodeIgnoreCase("E2")).thenReturn(true);

        assertThatThrownBy(() -> service.update(1L, employeeRequest("E2", "ann@example.com", null, null)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void updateRejectsDuplicateEmailChange() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(employeeRepository.existsByEmailIgnoreCase("new@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.update(1L, employeeRequest("E1", "new@example.com", null, null)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void updateAppliesChanges() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(departmentRepository.findById(4L)).thenReturn(Optional.of(department));

        EmployeeDtos.EmployeeResponse response = service.update(1L, employeeRequest("E1", "ANN@example.com", null, null));

        assertThat(response.email()).isEqualTo("ann@example.com");
        verify(employeeRepository).save(employee);
    }

    @Test
    void deleteDeactivatesActiveEmployee() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));

        service.delete(1L);

        assertThat(employee.getStatus()).isEqualTo(EmployeeStatus.INACTIVE);
        verify(employeeRepository).save(employee);
    }

    @Test
    void deleteKeepsNonActiveEmployeeUntouched() {
        employee.setStatus(EmployeeStatus.TERMINATED);
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));

        service.delete(1L);

        verify(employeeRepository, never()).save(any());
    }

    @Test
    void listsDepartments() {
        when(departmentRepository.findAll()).thenReturn(List.of(department));

        assertThat(service.departments()).hasSize(1);
    }

    @Test
    void createDepartmentRejectsDuplicateCode() {
        when(departmentRepository.existsByCodeIgnoreCase("PROD")).thenReturn(true);

        assertThatThrownBy(() -> service.createDepartment(departmentRequest("PROD", null)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void createDepartmentResolvesManager() {
        when(departmentRepository.existsByCodeIgnoreCase(" PROD ")).thenReturn(false);
        when(employeeRepository.findById(7L)).thenReturn(Optional.of(manager));
        when(departmentRepository.save(any(Department.class))).thenAnswer(inv -> {
            Department saved = inv.getArgument(0);
            saved.setId(8L);
            return saved;
        });

        EmployeeDtos.DepartmentResponse response = service.createDepartment(departmentRequest(" PROD ", 7L));

        assertThat(response.id()).isEqualTo(8L);
        assertThat(response.managerId()).isEqualTo(7L);
        assertThat(response.managerName()).isEqualTo("Max Boss");
    }

    @Test
    void createDepartmentWithoutManager() {
        when(departmentRepository.existsByCodeIgnoreCase("PROD")).thenReturn(false);
        when(departmentRepository.save(any(Department.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThat(service.createDepartment(departmentRequest("PROD", null)).managerId()).isNull();
    }

    @Test
    void updateDepartmentRejectsDuplicateCodeChange() {
        when(departmentRepository.findById(4L)).thenReturn(Optional.of(department));
        when(departmentRepository.existsByCodeIgnoreCase("OPS")).thenReturn(true);

        assertThatThrownBy(() -> service.updateDepartment(4L, departmentRequest("OPS", null)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void updateDepartmentAppliesChanges() {
        when(departmentRepository.findById(4L)).thenReturn(Optional.of(department));
        when(departmentRepository.existsByCodeIgnoreCase("OPS")).thenReturn(false);

        EmployeeDtos.DepartmentResponse response = service.updateDepartment(4L, departmentRequest("OPS", null));

        assertThat(response.code()).isEqualTo("OPS");
        verify(departmentRepository).save(department);
    }

    @Test
    void deleteDepartmentRejectsWhenEmployeesAssigned() {
        when(departmentRepository.findById(4L)).thenReturn(Optional.of(department));
        when(employeeRepository.findByDepartmentId(4L)).thenReturn(List.of(employee));

        assertThatThrownBy(() -> service.deleteDepartment(4L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("cannot be deleted");
        verify(departmentRepository, never()).delete(any());
    }

    @Test
    void deleteDepartmentRemovesWhenEmpty() {
        when(departmentRepository.findById(4L)).thenReturn(Optional.of(department));
        when(employeeRepository.findByDepartmentId(4L)).thenReturn(List.of());

        service.deleteDepartment(4L);

        verify(departmentRepository).delete(department);
        verify(auditService).record(eq("DEPARTMENT_DELETE"), eq("Department"), eq("4"), any());
    }
}
