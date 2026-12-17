package com.salonease.payment.controller;

import com.salonease.common.ApiResponse;
import com.salonease.payment.dto.GenerateQrRequest;
import com.salonease.payment.dto.PaymentAttemptResponse;
import com.salonease.payment.dto.PaymentReceiptResponse;
import com.salonease.payment.dto.PaymentRecordResponse;
import com.salonease.payment.dto.RecordBalancePaymentRequest;
import com.salonease.payment.service.BalancePaymentService;
import com.salonease.payment.service.PaymentService;
import com.salonease.security.UserPrincipal;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final BalancePaymentService balancePaymentService;

    public PaymentController(PaymentService paymentService,
                             BalancePaymentService balancePaymentService) {
        this.paymentService = paymentService;
        this.balancePaymentService = balancePaymentService;
    }

    @PostMapping("/qr")
    public ResponseEntity<ApiResponse<PaymentAttemptResponse>> generateQr(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody GenerateQrRequest request) {
        PaymentAttemptResponse response = paymentService.generateAdvanceQr(principal.getId(), request.bookingId());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Unique UPI QR generated for 20% advance", response));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<PaymentAttemptResponse>> getAttempt(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        boolean isAdmin = principal.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return ResponseEntity.ok(ApiResponse.ok(
                paymentService.getPaymentAttempt(id, principal.getId(), isAdmin)));
    }

    @PostMapping(value = "/{id}/submit", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<PaymentAttemptResponse>> submitUtrMultipart(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam("transactionReference") String transactionReference,
            @RequestParam(value = "customerPaidAt", required = false) Instant customerPaidAt,
            @RequestPart(value = "evidence", required = false) MultipartFile evidence) {
        PaymentAttemptResponse response = paymentService.submitTransactionReference(
                id, principal.getId(), transactionReference, customerPaidAt, evidence);
        return ResponseEntity.ok(ApiResponse.ok(
                "Transaction reference submitted. Your slot is preserved while admin verifies your payment.",
                response));
    }

    @GetMapping("/booking/{bookingId}/attempts")
    public ResponseEntity<ApiResponse<List<PaymentAttemptResponse>>> bookingAttempts(
            @PathVariable Long bookingId,
            @AuthenticationPrincipal UserPrincipal principal) {
        boolean isAdmin = principal.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return ResponseEntity.ok(ApiResponse.ok(
                paymentService.listAttemptsForBooking(bookingId, principal.getId(), isAdmin)));
    }

    @GetMapping("/my")
    public ResponseEntity<ApiResponse<List<PaymentRecordResponse>>> myPayments(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(paymentService.listMyPayments(principal.getId())));
    }

    @PostMapping("/balance")
    @PreAuthorize("hasAnyRole('STAFF', 'ADMIN')")
    public ResponseEntity<ApiResponse<PaymentRecordResponse>> recordBalance(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody RecordBalancePaymentRequest request) {
        boolean isAdmin = principal.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        boolean isStaff = principal.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_STAFF"));
        PaymentRecordResponse record = balancePaymentService.recordBalancePayment(
                principal.getId(), isAdmin, isStaff, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Balance payment recorded", record));
    }

    @GetMapping("/receipt/{id}")
    public ResponseEntity<ApiResponse<PaymentReceiptResponse>> getReceipt(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        boolean isAdmin = principal.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        boolean isStaff = principal.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_STAFF"));
        return ResponseEntity.ok(ApiResponse.ok(
                balancePaymentService.getReceiptByPaymentId(id, principal.getId(), isAdmin, isStaff)));
    }

    @GetMapping("/booking/{bookingId}/receipts")
    public ResponseEntity<ApiResponse<List<PaymentReceiptResponse>>> getBookingReceipts(
            @PathVariable Long bookingId,
            @AuthenticationPrincipal UserPrincipal principal) {
        boolean isAdmin = principal.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        boolean isStaff = principal.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_STAFF"));
        return ResponseEntity.ok(ApiResponse.ok(
                balancePaymentService.getReceiptsForBooking(bookingId, principal.getId(), isAdmin, isStaff)));
    }
}
