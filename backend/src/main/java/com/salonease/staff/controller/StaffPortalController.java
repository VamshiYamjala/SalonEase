package com.salonease.staff.controller;

import com.salonease.booking.dto.BookingResponse;
import com.salonease.booking.dto.UpdateBookingStatusRequest;
import com.salonease.booking.service.BookingLifecycleService;
import com.salonease.booking.service.BookingService;
import com.salonease.common.ApiResponse;
import com.salonease.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/staff-portal")
@PreAuthorize("hasAnyRole('STAFF', 'ADMIN')")
public class StaffPortalController {

    private final BookingLifecycleService lifecycleService;
    private final BookingService bookingService;

    public StaffPortalController(BookingLifecycleService lifecycleService,
                                 BookingService bookingService) {
        this.lifecycleService = lifecycleService;
        this.bookingService = bookingService;
    }

    @GetMapping("/appointments")
    public ResponseEntity<ApiResponse<List<BookingResponse>>> myAssignedAppointments(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(lifecycleService.listStaffAppointments(principal.getId())));
    }

    @GetMapping("/appointments/{id}")
    public ResponseEntity<ApiResponse<BookingResponse>> getAssignedAppointment(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        boolean isAdmin = principal.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        boolean isStaff = principal.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_STAFF"));
        return ResponseEntity.ok(ApiResponse.ok(
                bookingService.getBookingForActor(id, principal.getId(), isAdmin, isStaff)));
    }

    @PutMapping("/appointments/{id}/status")
    public ResponseEntity<ApiResponse<BookingResponse>> updateAppointmentStatus(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody UpdateBookingStatusRequest request) {
        boolean isAdmin = principal.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        boolean isStaff = principal.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_STAFF"));
        return ResponseEntity.ok(ApiResponse.ok("Appointment status updated",
                lifecycleService.updateAppointmentStatus(id, principal.getId(), isAdmin, isStaff, request)));
    }
}
