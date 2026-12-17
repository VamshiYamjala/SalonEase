package com.salonease.staff.dto;

import com.salonease.staff.entity.StaffLeave;

import java.time.LocalDate;
import java.time.LocalTime;

public record StaffLeaveResponse(
        Long id,
        Long staffId,
        LocalDate leaveDate,
        boolean fullDay,
        LocalTime startTime,
        LocalTime endTime,
        String reason
) {
    public static StaffLeaveResponse from(StaffLeave leave) {
        return new StaffLeaveResponse(
                leave.getId(),
                leave.getStaff().getId(),
                leave.getLeaveDate(),
                leave.isFullDay(),
                leave.getStartTime(),
                leave.getEndTime(),
                leave.getReason()
        );
    }
}
