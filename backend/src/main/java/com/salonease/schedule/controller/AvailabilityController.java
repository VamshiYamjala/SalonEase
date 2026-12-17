package com.salonease.schedule.controller;

import com.salonease.booking.entity.BookingType;
import com.salonease.common.ApiResponse;
import com.salonease.schedule.dto.AvailabilityResponse;
import com.salonease.schedule.service.AvailabilityService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/availability")
public class AvailabilityController {

    private final AvailabilityService availabilityService;

    public AvailabilityController(AvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<AvailabilityResponse>> getAvailability(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam List<Long> serviceIds,
            @RequestParam(required = false) Long stylistId,
            @RequestParam(defaultValue = "SALON") BookingType bookingType,
            @RequestParam(required = false) Long serviceAreaId) {
        return ResponseEntity.ok(ApiResponse.ok(
                availabilityService.getAvailability(date, serviceIds, stylistId, bookingType, serviceAreaId)));
    }
}
