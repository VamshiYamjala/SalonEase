package com.salonease.staff.dto;

import com.salonease.staff.entity.StaffSchedule;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.time.LocalTime;

public record StaffScheduleDayDto(
        @Min(1) @Max(7)
        int dayOfWeek,
        boolean workingDay,
        LocalTime startTime,
        LocalTime endTime,
        LocalTime breakStart,
        LocalTime breakEnd
) {
    public static StaffScheduleDayDto from(StaffSchedule s) {
        return new StaffScheduleDayDto(
                s.getDayOfWeek(),
                s.isWorkingDay(),
                s.getStartTime(),
                s.getEndTime(),
                s.getBreakStart(),
                s.getBreakEnd()
        );
    }
}
