package com.salonease.booking.controller;

import com.salonease.booking.entity.SalonSettings;
import com.salonease.booking.repository.SalonSettingsRepository;
import com.salonease.common.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;

@RestController
@RequestMapping("/api/admin/settings")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSettingsController {

    private final SalonSettingsRepository settingsRepository;

    public AdminSettingsController(SalonSettingsRepository settingsRepository) {
        this.settingsRepository = settingsRepository;
    }

    public record SalonSettingsDto(
            @NotBlank @Size(max = 120) String salonName,
            @NotBlank @Size(max = 64) String salonTimezone,
            @NotBlank @Email String contactEmail,
            @NotBlank @Size(max = 30) String contactPhone,
            @NotBlank @Size(max = 500) String address,
            @NotNull LocalTime openingTime,
            @NotNull LocalTime closingTime,
            @Min(5) @Max(60) int slotIntervalMinutes,
            @Min(0) @Max(168) int minCancellationNoticeHours,
            @NotNull @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal defaultRefundPercentage,
            @NotNull @DecimalMin("0.00") BigDecimal cancellationFee,
            boolean advanceRefundable,
            @Min(0) @Max(168) int allowRescheduleHoursBefore,
            @Min(0) @Max(10) int maxReschedulesPerBooking,
            String lateCancellationPolicy,
            String noShowPolicy,
            String homeServiceCancellationPolicy
    ) {
        static SalonSettingsDto from(SalonSettings s) {
            return new SalonSettingsDto(
                    s.getSalonName(), s.getSalonTimezone(), s.getContactEmail(), s.getContactPhone(),
                    s.getAddress(), s.getOpeningTime(), s.getClosingTime(), s.getSlotIntervalMinutes(),
                    s.getMinCancellationNoticeHours(), s.getDefaultRefundPercentage(), s.getCancellationFee(),
                    s.isAdvanceRefundable(), s.getAllowRescheduleHoursBefore(), s.getMaxReschedulesPerBooking(),
                    s.getLateCancellationPolicy(), s.getNoShowPolicy(), s.getHomeServiceCancellationPolicy()
            );
        }
    }

    @GetMapping
    public ResponseEntity<ApiResponse<SalonSettingsDto>> getSettings() {
        SalonSettings settings = settingsRepository.findTopByOrderByIdAsc()
                .orElseThrow(() -> new IllegalStateException("Salon settings missing"));
        return ResponseEntity.ok(ApiResponse.ok(SalonSettingsDto.from(settings)));
    }

    @PutMapping
    public ResponseEntity<ApiResponse<SalonSettingsDto>> updateSettings(@Valid @RequestBody SalonSettingsDto dto) {
        SalonSettings s = settingsRepository.findTopByOrderByIdAsc()
                .orElseThrow(() -> new IllegalStateException("Salon settings missing"));
        s.setSalonName(dto.salonName().trim());
        s.setSalonTimezone(dto.salonTimezone().trim());
        s.setContactEmail(dto.contactEmail().trim());
        s.setContactPhone(dto.contactPhone().trim());
        s.setAddress(dto.address().trim());
        s.setOpeningTime(dto.openingTime());
        s.setClosingTime(dto.closingTime());
        s.setSlotIntervalMinutes(dto.slotIntervalMinutes());
        s.setMinCancellationNoticeHours(dto.minCancellationNoticeHours());
        s.setDefaultRefundPercentage(dto.defaultRefundPercentage());
        s.setCancellationFee(dto.cancellationFee());
        s.setAdvanceRefundable(dto.advanceRefundable());
        s.setAllowRescheduleHoursBefore(dto.allowRescheduleHoursBefore());
        s.setMaxReschedulesPerBooking(dto.maxReschedulesPerBooking());
        s.setLateCancellationPolicy(dto.lateCancellationPolicy());
        s.setNoShowPolicy(dto.noShowPolicy());
        s.setHomeServiceCancellationPolicy(dto.homeServiceCancellationPolicy());
        s.setUpdatedAt(Instant.now());
        return ResponseEntity.ok(ApiResponse.ok("Settings updated",
                SalonSettingsDto.from(settingsRepository.save(s))));
    }
}
