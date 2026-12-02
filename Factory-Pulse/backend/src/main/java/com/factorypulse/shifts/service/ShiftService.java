package com.factorypulse.shifts.service;

import com.factorypulse.common.dto.PageResponse;
import com.factorypulse.shifts.dto.ShiftDtos;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface ShiftService {

    List<ShiftDtos.ShiftResponse> shifts();

    ShiftDtos.ShiftResponse createShift(ShiftDtos.ShiftRequest request);

    ShiftDtos.ShiftResponse updateShift(Long id, ShiftDtos.ShiftRequest request);

    void deleteShift(Long id);

    PageResponse<ShiftDtos.ShiftScheduleResponse> schedules(Long lineId, LocalDate from, LocalDate to, Pageable pageable);

    ShiftDtos.ShiftScheduleResponse createSchedule(ShiftDtos.ShiftScheduleRequest request);

    ShiftDtos.ShiftScheduleResponse updateSchedule(Long id, ShiftDtos.ShiftScheduleRequest request);

    void deleteSchedule(Long id);

    PageResponse<ShiftDtos.AttendanceResponse> attendance(Long employeeId, LocalDate from, LocalDate to,
                                                           Pageable pageable);

    ShiftDtos.AttendanceResponse recordAttendance(ShiftDtos.AttendanceRequest request);

    void deleteAttendance(Long id);

    Map<String, Long> attendanceSummary(LocalDate from, LocalDate to);
}
