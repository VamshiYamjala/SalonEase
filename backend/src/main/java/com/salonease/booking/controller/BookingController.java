package com.salonease.booking.controller;

import com.salonease.booking.dto.BookingResponse;
import com.salonease.booking.dto.CancelBookingRequest;
import com.salonease.booking.dto.CancellationResponse;
import com.salonease.booking.dto.ConfirmHoldBookingRequest;
import com.salonease.booking.dto.CreateBookingHoldRequest;
import com.salonease.booking.dto.RescheduleBookingRequest;
import com.salonease.booking.service.BookingLifecycleService;
import com.salonease.booking.service.BookingService;
import com.salonease.common.ApiResponse;
import com.salonease.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;
    private final BookingLifecycleService lifecycleService;

    public BookingController(BookingService bookingService,
                             BookingLifecycleService lifecycleService) {
        this.bookingService = bookingService;
        this.lifecycleService = lifecycleService;
    }

    @PostMapping("/hold")
    public ResponseEntity<ApiResponse<BookingResponse>> createHold(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateBookingHoldRequest request) {
        BookingResponse booking = bookingService.createHold(principal.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Slot reserved for 5 minutes. Proceed to advance payment.", booking));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<BookingResponse>> confirmHold(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ConfirmHoldBookingRequest request) {
        BookingResponse booking = bookingService.confirmHoldForPayment(principal.getId(), request);
        return ResponseEntity.ok(ApiResponse.ok("Booking hold validated", booking));
    }

    @GetMapping("/my")
    public ResponseEntity<ApiResponse<List<BookingResponse>>> myBookings(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(bookingService.listCustomerBookings(principal.getId())));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<BookingResponse>> getBooking(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        boolean isAdmin = principal.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        boolean isStaff = principal.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_STAFF"));
        return ResponseEntity.ok(ApiResponse.ok(
                bookingService.getBookingForActor(id, principal.getId(), isAdmin, isStaff)));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<CancellationResponse>> cancelBooking(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CancelBookingRequest request) {
        boolean isAdmin = principal.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return ResponseEntity.ok(ApiResponse.ok("Booking cancelled",
                lifecycleService.cancelBooking(id, principal.getId(), isAdmin, request)));
    }

    @PostMapping("/{id}/reschedule")
    public ResponseEntity<ApiResponse<BookingResponse>> rescheduleBooking(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody RescheduleBookingRequest request) {
        boolean isAdmin = principal.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return ResponseEntity.ok(ApiResponse.ok("Booking rescheduled",
                lifecycleService.rescheduleBooking(id, principal.getId(), isAdmin, request)));
    }
}
