package com.salonease.booking.controller;

import com.salonease.booking.dto.BookingResponse;
import com.salonease.booking.dto.CancellationResponse;
import com.salonease.booking.dto.ProcessRefundRequest;
import com.salonease.booking.dto.UpdateBookingStatusRequest;
import com.salonease.booking.service.BookingLifecycleService;
import com.salonease.booking.service.BookingService;
import com.salonease.common.ApiResponse;
import com.salonease.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminBookingController {

    private final BookingLifecycleService lifecycleService;
    private final BookingService bookingService;

    public AdminBookingController(BookingLifecycleService lifecycleService,
                                  BookingService bookingService) {
        this.lifecycleService = lifecycleService;
        this.bookingService = bookingService;
    }

    @GetMapping("/bookings")
    public ResponseEntity<ApiResponse<List<BookingResponse>>> allBookings() {
        return ResponseEntity.ok(ApiResponse.ok(lifecycleService.listAllBookingsForAdmin()));
    }

    @GetMapping("/bookings/{id}")
    public ResponseEntity<ApiResponse<BookingResponse>> getBooking(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(
                bookingService.getBookingForActor(id, principal.getId(), true, false)));
    }

    @PutMapping("/bookings/{id}/status")
    public ResponseEntity<ApiResponse<BookingResponse>> updateBookingStatus(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody UpdateBookingStatusRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Booking status updated",
                lifecycleService.updateAppointmentStatus(id, principal.getId(), true, false, request)));
    }

    @GetMapping("/cancellations")
    public ResponseEntity<ApiResponse<List<CancellationResponse>>> listCancellations() {
        return ResponseEntity.ok(ApiResponse.ok(lifecycleService.listCancellations()));
    }

    @PostMapping("/cancellations/{id}/refund")
    public ResponseEntity<ApiResponse<CancellationResponse>> processRefund(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ProcessRefundRequest request,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(ApiResponse.ok("Refund decision recorded",
                lifecycleService.processRefund(id, principal.getId(), request, httpRequest.getRemoteAddr())));
    }
}
