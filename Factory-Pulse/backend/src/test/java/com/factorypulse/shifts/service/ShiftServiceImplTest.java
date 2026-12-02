package com.factorypulse.shifts.service;

import com.factorypulse.audit.service.AuditService;
import com.factorypulse.common.enums.AttendanceStatus;
import com.factorypulse.common.enums.ShiftStatus;
import com.factorypulse.common.exception.BusinessException;
import com.factorypulse.common.exception.ResourceNotFoundException;
import com.factorypulse.employees.entity.Employee;
import com.factorypulse.employees.repository.EmployeeRepository;
import com.factorypulse.productionlines.entity.ProductionLine;
import com.factorypulse.productionlines.repository.ProductionLineRepository;
import com.factorypulse.shifts.dto.ShiftDtos;
import com.factorypulse.shifts.entity.Attendance;
import com.factorypulse.shifts.entity.Shift;
import com.factorypulse.shifts.entity.ShiftSchedule;
import com.factorypulse.shifts.repository.AttendanceRepository;
import com.factorypulse.shifts.repository.ShiftRepository;
import com.factorypulse.shifts.repository.ShiftScheduleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShiftServiceImplTest {

    @Mock private ShiftRepository shiftRepository;
    @Mock private ShiftScheduleRepository scheduleRepository;
    @Mock private AttendanceRepository attendanceRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private ProductionLineRepository lineRepository;
    @Mock private AuditService auditService;

    @InjectMocks private ShiftServiceImpl service;

    private final Pageable pageable = PageRequest.of(0, 10);
    private Shift morning;
    private ProductionLine line;
    private Employee employee;

    @BeforeEach
    void setUp() {
        morning = new Shift();
        morning.setId(1L);
        morning.setCode("MORNING");
        morning.setName("Morning");
        morning.setStartTime(LocalTime.of(6, 0));
        morning.setEndTime(LocalTime.of(14, 0));
        morning.setActive(true);

        line = new ProductionLine();
        line.setId(3L);
        line.setCode("L1");
        line.setName("Line 1");

        employee = new Employee();
        employee.setId(9L);
        employee.setEmployeeCode("E1");
        employee.setFirstName("Ann");
        employee.setLastName("Lee");
    }

    private ShiftDtos.ShiftRequest shiftRequest(String code, String name, Boolean active) {
        return new ShiftDtos.ShiftRequest(code, name, LocalTime.of(6, 0), LocalTime.of(14, 0), "desc", active);
    }

    private ShiftSchedule schedule() {
        ShiftSchedule schedule = new ShiftSchedule();
        schedule.setId(4L);
        schedule.setScheduleDate(LocalDate.now());
        schedule.setShift(morning);
        schedule.setProductionLine(line);
        schedule.setStatus(ShiftStatus.PLANNED);
        return schedule;
    }

    @Test
    void listsShifts() {
        when(shiftRepository.findAll()).thenReturn(List.of(morning));

        assertThat(service.shifts()).hasSize(1).first().extracting(ShiftDtos.ShiftResponse::code).isEqualTo("MORNING");
    }

    @Test
    void createShiftRejectsDuplicateCode() {
        when(shiftRepository.existsByCodeIgnoreCase("MORNING")).thenReturn(true);

        assertThatThrownBy(() -> service.createShift(shiftRequest("MORNING", "Morning", true)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void createShiftTrimsFieldsAndDefaultsActive() {
        when(shiftRepository.existsByCodeIgnoreCase(" M1 ")).thenReturn(false);
        when(shiftRepository.save(any(Shift.class))).thenAnswer(inv -> {
            Shift shift = inv.getArgument(0);
            shift.setId(10L);
            return shift;
        });

        ShiftDtos.ShiftResponse response = service.createShift(shiftRequest(" M1 ", " Morning ", null));

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.code()).isEqualTo("M1");
        assertThat(response.name()).isEqualTo("Morning");
        assertThat(response.active()).isTrue();
        verify(auditService).record(eq("SHIFT_CREATE"), eq("Shift"), eq("10"), any());
    }

    @Test
    void updateShiftRejectsDuplicateCodeChange() {
        when(shiftRepository.findById(1L)).thenReturn(Optional.of(morning));
        when(shiftRepository.existsByCodeIgnoreCase("EVENING")).thenReturn(true);

        assertThatThrownBy(() -> service.updateShift(1L, shiftRequest("EVENING", "Evening", true)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void updateShiftAppliesChanges() {
        when(shiftRepository.findById(1L)).thenReturn(Optional.of(morning));
        when(shiftRepository.existsByCodeIgnoreCase("EVENING")).thenReturn(false);

        ShiftDtos.ShiftResponse response = service.updateShift(1L, shiftRequest("EVENING", "Evening", false));

        assertThat(response.code()).isEqualTo("EVENING");
        assertThat(response.active()).isFalse();
        verify(shiftRepository).save(morning);
    }

    @Test
    void deleteShiftDeactivates() {
        when(shiftRepository.findById(1L)).thenReturn(Optional.of(morning));

        service.deleteShift(1L);

        assertThat(morning.isActive()).isFalse();
        verify(shiftRepository).save(morning);
        verify(auditService).record(eq("SHIFT_DEACTIVATE"), eq("Shift"), eq("1"), any());
    }

    @Test
    void schedulesMapsFilteredPage() {
        when(scheduleRepository.filter(eq(3L), any(), any(), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(schedule()), pageable, 1));

        ShiftDtos.ShiftScheduleResponse response = service.schedules(3L, null, null, pageable).content().get(0);

        assertThat(response.shiftId()).isEqualTo(1L);
        assertThat(response.lineId()).isEqualTo(3L);
    }

    @Test
    void createScheduleRejectsDuplicate() {
        when(scheduleRepository.existsByProductionLineIdAndShiftIdAndScheduleDate(3L, 1L, LocalDate.now()))
                .thenReturn(true);

        assertThatThrownBy(() -> service.createSchedule(new ShiftDtos.ShiftScheduleRequest(
                LocalDate.now(), 1L, 3L, null, ShiftStatus.PLANNED, null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void createScheduleResolvesRelationships() {
        when(scheduleRepository.existsByProductionLineIdAndShiftIdAndScheduleDate(3L, 1L, LocalDate.now()))
                .thenReturn(false);
        when(shiftRepository.findById(1L)).thenReturn(Optional.of(morning));
        when(lineRepository.findById(3L)).thenReturn(Optional.of(line));

        ShiftDtos.ShiftScheduleResponse response = service.createSchedule(new ShiftDtos.ShiftScheduleRequest(
                LocalDate.now(), 1L, 3L, null, ShiftStatus.PLANNED, "notes"));

        assertThat(response.shiftId()).isEqualTo(1L);
        assertThat(response.lineId()).isEqualTo(3L);
        assertThat(response.supervisorId()).isNull();
    }

    @Test
    void createScheduleRejectsMissingLine() {
        when(scheduleRepository.existsByProductionLineIdAndShiftIdAndScheduleDate(3L, 1L, LocalDate.now()))
                .thenReturn(false);
        when(shiftRepository.findById(1L)).thenReturn(Optional.of(morning));
        when(lineRepository.findById(3L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createSchedule(new ShiftDtos.ShiftScheduleRequest(
                LocalDate.now(), 1L, 3L, null, ShiftStatus.PLANNED, null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateScheduleAppliesChanges() {
        ShiftSchedule schedule = schedule();
        when(scheduleRepository.findById(4L)).thenReturn(Optional.of(schedule));
        when(shiftRepository.findById(1L)).thenReturn(Optional.of(morning));
        when(lineRepository.findById(3L)).thenReturn(Optional.of(line));

        ShiftDtos.ShiftScheduleResponse response = service.updateSchedule(4L, new ShiftDtos.ShiftScheduleRequest(
                LocalDate.now().plusDays(1), 1L, 3L, null, ShiftStatus.ACTIVE, "updated"));

        assertThat(response.status()).isEqualTo(ShiftStatus.ACTIVE);
        assertThat(response.notes()).isEqualTo("updated");
    }

    @Test
    void deleteScheduleRejectsMissing() {
        when(scheduleRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteSchedule(99L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void attendanceMapsFilteredPage() {
        Attendance attendance = new Attendance();
        attendance.setId(5L);
        attendance.setEmployee(employee);
        attendance.setAttendanceDate(LocalDate.now());
        attendance.setStatus(AttendanceStatus.PRESENT);
        when(attendanceRepository.filter(eq(9L), any(), any(), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(attendance), pageable, 1));

        ShiftDtos.AttendanceResponse response = service.attendance(9L, null, null, pageable).content().get(0);

        assertThat(response.employeeId()).isEqualTo(9L);
        assertThat(response.status()).isEqualTo(AttendanceStatus.PRESENT);
    }

    @Test
    void recordAttendanceCreatesNewRecord() {
        when(attendanceRepository.findByEmployeeIdAndAttendanceDate(9L, LocalDate.now())).thenReturn(Optional.empty());
        when(employeeRepository.findById(9L)).thenReturn(Optional.of(employee));
        when(attendanceRepository.save(any(Attendance.class))).thenAnswer(inv -> {
            Attendance attendance = inv.getArgument(0);
            attendance.setId(6L);
            return attendance;
        });

        ShiftDtos.AttendanceResponse response = service.recordAttendance(new ShiftDtos.AttendanceRequest(
                9L, LocalDate.now(), null, null, null, AttendanceStatus.LATE, null, "late"));

        assertThat(response.id()).isEqualTo(6L);
        assertThat(response.employeeId()).isEqualTo(9L);
        assertThat(response.overtimeHours()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void recordAttendanceUpdatesExistingRecord() {
        Attendance existing = new Attendance();
        existing.setId(7L);
        existing.setEmployee(employee);
        existing.setAttendanceDate(LocalDate.now());
        when(attendanceRepository.findByEmployeeIdAndAttendanceDate(9L, LocalDate.now()))
                .thenReturn(Optional.of(existing));

        ShiftDtos.AttendanceResponse response = service.recordAttendance(new ShiftDtos.AttendanceRequest(
                9L, LocalDate.now(), null, null, null, AttendanceStatus.ABSENT, BigDecimal.ONE, null));

        assertThat(response.status()).isEqualTo(AttendanceStatus.ABSENT);
        assertThat(existing.getOvertimeHours()).isEqualByComparingTo(BigDecimal.ONE);
        verify(employeeRepository, never()).findById(any());
    }

    @Test
    void recordAttendanceRejectsMissingEmployee() {
        when(attendanceRepository.findByEmployeeIdAndAttendanceDate(9L, LocalDate.now())).thenReturn(Optional.empty());
        when(employeeRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.recordAttendance(new ShiftDtos.AttendanceRequest(
                9L, LocalDate.now(), null, null, null, AttendanceStatus.PRESENT, null, null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteAttendanceRejectsMissing() {
        when(attendanceRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteAttendance(99L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void attendanceSummaryMapsCounts() {
        when(attendanceRepository.countByStatusBetween(LocalDate.now().minusDays(1), LocalDate.now()))
                .thenReturn(List.<Object[]>of(new Object[]{AttendanceStatus.PRESENT, 5L},
                        new Object[]{AttendanceStatus.ABSENT, 2L}));

        Map<String, Long> summary = service.attendanceSummary(LocalDate.now().minusDays(1), LocalDate.now());

        assertThat(summary).containsEntry("PRESENT", 5L).containsEntry("ABSENT", 2L);
    }
}
