package com.factorypulse.shifts.service;

import com.factorypulse.audit.service.AuditService;
import com.factorypulse.common.dto.PageResponse;
import com.factorypulse.common.exception.BusinessException;
import com.factorypulse.common.exception.ResourceNotFoundException;
import com.factorypulse.employees.repository.EmployeeRepository;
import com.factorypulse.productionlines.repository.ProductionLineRepository;
import com.factorypulse.shifts.dto.ShiftDtos;
import com.factorypulse.shifts.entity.Attendance;
import com.factorypulse.shifts.entity.Shift;
import com.factorypulse.shifts.entity.ShiftSchedule;
import com.factorypulse.shifts.repository.AttendanceRepository;
import com.factorypulse.shifts.repository.ShiftRepository;
import com.factorypulse.shifts.repository.ShiftScheduleRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ShiftServiceImpl implements ShiftService {

    private final ShiftRepository shiftRepository;
    private final ShiftScheduleRepository scheduleRepository;
    private final AttendanceRepository attendanceRepository;
    private final EmployeeRepository employeeRepository;
    private final ProductionLineRepository lineRepository;
    private final AuditService auditService;

    public ShiftServiceImpl(ShiftRepository shiftRepository, ShiftScheduleRepository scheduleRepository,
                            AttendanceRepository attendanceRepository, EmployeeRepository employeeRepository,
                            ProductionLineRepository lineRepository, AuditService auditService) {
        this.shiftRepository = shiftRepository;
        this.scheduleRepository = scheduleRepository;
        this.attendanceRepository = attendanceRepository;
        this.employeeRepository = employeeRepository;
        this.lineRepository = lineRepository;
        this.auditService = auditService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ShiftDtos.ShiftResponse> shifts() {
        return shiftRepository.findAll().stream().map(ShiftDtos.ShiftResponse::from).toList();
    }

    @Override
    @Transactional
    public ShiftDtos.ShiftResponse createShift(ShiftDtos.ShiftRequest request) {
        if (shiftRepository.existsByCodeIgnoreCase(request.code())) {
            throw new BusinessException("Shift code already exists");
        }
        Shift shift = new Shift();
        apply(shift, request);
        shiftRepository.save(shift);
        auditService.record("SHIFT_CREATE", "Shift", String.valueOf(shift.getId()), "Created shift " + shift.getCode());
        return ShiftDtos.ShiftResponse.from(shift);
    }

    @Override
    @Transactional
    public ShiftDtos.ShiftResponse updateShift(Long id, ShiftDtos.ShiftRequest request) {
        Shift shift = findShift(id);
        if (!shift.getCode().equalsIgnoreCase(request.code()) && shiftRepository.existsByCodeIgnoreCase(request.code())) {
            throw new BusinessException("Shift code already exists");
        }
        apply(shift, request);
        shiftRepository.save(shift);
        auditService.record("SHIFT_UPDATE", "Shift", String.valueOf(id), "Updated shift " + shift.getCode());
        return ShiftDtos.ShiftResponse.from(shift);
    }

    @Override
    @Transactional
    public void deleteShift(Long id) {
        Shift shift = findShift(id);
        shift.setActive(false);
        shiftRepository.save(shift);
        auditService.record("SHIFT_DEACTIVATE", "Shift", String.valueOf(id), "Deactivated shift " + shift.getCode());
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ShiftDtos.ShiftScheduleResponse> schedules(Long lineId, LocalDate from, LocalDate to,
                                                                    Pageable pageable) {
        Page<ShiftSchedule> page = scheduleRepository.filter(lineId, from, to, pageable);
        return PageResponse.from(page, ShiftDtos.ShiftScheduleResponse::from);
    }

    @Override
    @Transactional
    public ShiftDtos.ShiftScheduleResponse createSchedule(ShiftDtos.ShiftScheduleRequest request) {
        if (scheduleRepository.existsByProductionLineIdAndShiftIdAndScheduleDate(
                request.lineId(), request.shiftId(), request.scheduleDate())) {
            throw new BusinessException("A schedule already exists for this line, date and shift");
        }
        ShiftSchedule schedule = new ShiftSchedule();
        apply(schedule, request);
        scheduleRepository.save(schedule);
        auditService.record("SHIFT_SCHEDULE_CREATE", "ShiftSchedule", String.valueOf(schedule.getId()),
                "Scheduled shift for " + request.scheduleDate());
        return ShiftDtos.ShiftScheduleResponse.from(schedule);
    }

    @Override
    @Transactional
    public ShiftDtos.ShiftScheduleResponse updateSchedule(Long id, ShiftDtos.ShiftScheduleRequest request) {
        ShiftSchedule schedule = scheduleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Shift schedule", id));
        apply(schedule, request);
        scheduleRepository.save(schedule);
        auditService.record("SHIFT_SCHEDULE_UPDATE", "ShiftSchedule", String.valueOf(id),
                "Updated shift schedule for " + request.scheduleDate());
        return ShiftDtos.ShiftScheduleResponse.from(schedule);
    }

    @Override
    @Transactional
    public void deleteSchedule(Long id) {
        ShiftSchedule schedule = scheduleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Shift schedule", id));
        scheduleRepository.delete(schedule);
        auditService.record("SHIFT_SCHEDULE_DELETE", "ShiftSchedule", String.valueOf(id), "Deleted shift schedule");
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ShiftDtos.AttendanceResponse> attendance(Long employeeId, LocalDate from, LocalDate to,
                                                                  Pageable pageable) {
        Page<Attendance> page = attendanceRepository.filter(employeeId, from, to, pageable);
        return PageResponse.from(page, ShiftDtos.AttendanceResponse::from);
    }

    @Override
    @Transactional
    public ShiftDtos.AttendanceResponse recordAttendance(ShiftDtos.AttendanceRequest request) {
        Attendance attendance = attendanceRepository
                .findByEmployeeIdAndAttendanceDate(request.employeeId(), request.attendanceDate())
                .orElseGet(Attendance::new);
        if (attendance.getId() == null) {
            attendance.setEmployee(employeeRepository.findById(request.employeeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Employee", request.employeeId())));
            attendance.setAttendanceDate(request.attendanceDate());
        }
        attendance.setShift(request.shiftId() == null ? null : findShift(request.shiftId()));
        attendance.setCheckIn(request.checkIn());
        attendance.setCheckOut(request.checkOut());
        attendance.setStatus(request.status());
        attendance.setOvertimeHours(request.overtimeHours() == null ? java.math.BigDecimal.ZERO : request.overtimeHours());
        attendance.setNotes(request.notes());
        attendanceRepository.save(attendance);
        auditService.record("ATTENDANCE_RECORD", "Attendance", String.valueOf(attendance.getId()),
                "Recorded attendance for employee " + request.employeeId());
        return ShiftDtos.AttendanceResponse.from(attendance);
    }

    @Override
    @Transactional
    public void deleteAttendance(Long id) {
        Attendance attendance = attendanceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Attendance", id));
        attendanceRepository.delete(attendance);
        auditService.record("ATTENDANCE_DELETE", "Attendance", String.valueOf(id), "Deleted attendance record");
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Long> attendanceSummary(LocalDate from, LocalDate to) {
        Map<String, Long> summary = new LinkedHashMap<>();
        attendanceRepository.countByStatusBetween(from, to)
                .forEach(row -> summary.put(String.valueOf(row[0]), (Long) row[1]));
        return summary;
    }

    private void apply(Shift shift, ShiftDtos.ShiftRequest request) {
        shift.setCode(request.code().trim());
        shift.setName(request.name().trim());
        shift.setStartTime(request.startTime());
        shift.setEndTime(request.endTime());
        shift.setDescription(request.description());
        shift.setActive(request.active() == null || request.active());
    }

    private void apply(ShiftSchedule schedule, ShiftDtos.ShiftScheduleRequest request) {
        schedule.setScheduleDate(request.scheduleDate());
        schedule.setShift(findShift(request.shiftId()));
        schedule.setProductionLine(lineRepository.findById(request.lineId())
                .orElseThrow(() -> new ResourceNotFoundException("Production line", request.lineId())));
        schedule.setSupervisor(request.supervisorId() == null ? null : employeeRepository.findById(request.supervisorId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee", request.supervisorId())));
        schedule.setStatus(request.status());
        schedule.setNotes(request.notes());
    }

    private Shift findShift(Long id) {
        return shiftRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Shift", id));
    }
}
