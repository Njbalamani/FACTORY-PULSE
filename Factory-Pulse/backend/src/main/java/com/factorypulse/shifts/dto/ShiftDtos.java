package com.factorypulse.shifts.dto;

import com.factorypulse.common.enums.AttendanceStatus;
import com.factorypulse.common.enums.ShiftStatus;
import com.factorypulse.shifts.entity.Attendance;
import com.factorypulse.shifts.entity.Shift;
import com.factorypulse.shifts.entity.ShiftSchedule;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

public final class ShiftDtos {

    private ShiftDtos() {
    }

    public record ShiftResponse(Long id, String code, String name, LocalTime startTime, LocalTime endTime,
                                String description, boolean active) {
        public static ShiftResponse from(Shift shift) {
            return new ShiftResponse(shift.getId(), shift.getCode(), shift.getName(), shift.getStartTime(),
                    shift.getEndTime(), shift.getDescription(), shift.isActive());
        }
    }

    public record ShiftRequest(
            @NotBlank @Size(max = 20) String code,
            @NotBlank @Size(max = 80) String name,
            @NotNull LocalTime startTime,
            @NotNull LocalTime endTime,
            @Size(max = 255) String description,
            Boolean active
    ) {
    }

    public record ShiftScheduleResponse(
            Long id,
            LocalDate scheduleDate,
            Long shiftId,
            String shiftName,
            Long lineId,
            String lineName,
            Long supervisorId,
            String supervisorName,
            ShiftStatus status,
            String notes
    ) {
        public static ShiftScheduleResponse from(ShiftSchedule schedule) {
            return new ShiftScheduleResponse(schedule.getId(), schedule.getScheduleDate(), schedule.getShift().getId(),
                    schedule.getShift().getName(), schedule.getProductionLine().getId(),
                    schedule.getProductionLine().getName(),
                    schedule.getSupervisor() == null ? null : schedule.getSupervisor().getId(),
                    schedule.getSupervisor() == null ? null : schedule.getSupervisor().getFullName(),
                    schedule.getStatus(), schedule.getNotes());
        }
    }

    public record ShiftScheduleRequest(
            @NotNull LocalDate scheduleDate,
            @NotNull Long shiftId,
            @NotNull Long lineId,
            Long supervisorId,
            @NotNull ShiftStatus status,
            @Size(max = 300) String notes
    ) {
    }

    public record AttendanceResponse(
            Long id,
            Long employeeId,
            String employeeName,
            LocalDate attendanceDate,
            Long shiftId,
            String shiftName,
            Instant checkIn,
            Instant checkOut,
            AttendanceStatus status,
            BigDecimal overtimeHours,
            String notes
    ) {
        public static AttendanceResponse from(Attendance attendance) {
            return new AttendanceResponse(attendance.getId(), attendance.getEmployee().getId(),
                    attendance.getEmployee().getFullName(), attendance.getAttendanceDate(),
                    attendance.getShift() == null ? null : attendance.getShift().getId(),
                    attendance.getShift() == null ? null : attendance.getShift().getName(),
                    attendance.getCheckIn(), attendance.getCheckOut(), attendance.getStatus(),
                    attendance.getOvertimeHours(), attendance.getNotes());
        }
    }

    public record AttendanceRequest(
            @NotNull Long employeeId,
            @NotNull LocalDate attendanceDate,
            Long shiftId,
            Instant checkIn,
            Instant checkOut,
            @NotNull AttendanceStatus status,
            @PositiveOrZero BigDecimal overtimeHours,
            @Size(max = 300) String notes
    ) {
    }
}
