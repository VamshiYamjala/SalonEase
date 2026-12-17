package com.salonease.payment.controller;

import com.salonease.common.ApiResponse;
import com.salonease.payment.dto.AdminPaymentDetailResponse;
import com.salonease.payment.dto.ApprovePaymentRequest;
import com.salonease.payment.dto.PaymentSettingsDto;
import com.salonease.payment.dto.RejectPaymentRequest;
import com.salonease.payment.service.EvidenceStorageService;
import com.salonease.payment.verification.AdminPaymentService;
import com.salonease.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminPaymentController {

    private final AdminPaymentService adminPaymentService;

    public AdminPaymentController(AdminPaymentService adminPaymentService) {
        this.adminPaymentService = adminPaymentService;
    }

    @GetMapping("/payments/pending")
    public ResponseEntity<ApiResponse<List<AdminPaymentDetailResponse>>> pendingPayments() {
        return ResponseEntity.ok(ApiResponse.ok(adminPaymentService.listPendingVerifications()));
    }

    @GetMapping("/payments/history")
    public ResponseEntity<ApiResponse<List<AdminPaymentDetailResponse>>> paymentHistory() {
        return ResponseEntity.ok(ApiResponse.ok(adminPaymentService.listVerificationHistory()));
    }

    @GetMapping("/payments/{id}")
    public ResponseEntity<ApiResponse<AdminPaymentDetailResponse>> getPaymentDetail(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(adminPaymentService.getPaymentDetail(id)));
    }

    @GetMapping("/payments/{id}/evidence")
    public ResponseEntity<byte[]> getPaymentEvidence(@PathVariable Long id) {
        EvidenceStorageService.LoadedEvidence evidence = adminPaymentService.loadEvidence(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + evidence.filename() + "\"")
                .contentType(MediaType.parseMediaType(evidence.contentType()))
                .body(evidence.bytes());
    }

    @PostMapping("/payments/{id}/approve")
    public ResponseEntity<ApiResponse<AdminPaymentDetailResponse>> approvePayment(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ApprovePaymentRequest request,
            HttpServletRequest httpRequest) {
        AdminPaymentDetailResponse detail = adminPaymentService.approvePayment(
                id, principal.getId(), request, httpRequest.getRemoteAddr());
        return ResponseEntity.ok(ApiResponse.ok("Payment approved and booking confirmed", detail));
    }

    @PostMapping("/payments/{id}/reject")
    public ResponseEntity<ApiResponse<AdminPaymentDetailResponse>> rejectPayment(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody RejectPaymentRequest request,
            HttpServletRequest httpRequest) {
        AdminPaymentDetailResponse detail = adminPaymentService.rejectPayment(
                id, principal.getId(), request, httpRequest.getRemoteAddr());
        return ResponseEntity.ok(ApiResponse.ok("Payment rejected", detail));
    }

    @GetMapping("/payment-settings")
    public ResponseEntity<ApiResponse<PaymentSettingsDto>> getPaymentSettings() {
        return ResponseEntity.ok(ApiResponse.ok(adminPaymentService.getPaymentSettings()));
    }

    @PutMapping("/payment-settings")
    public ResponseEntity<ApiResponse<PaymentSettingsDto>> updatePaymentSettings(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody PaymentSettingsDto dto,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(ApiResponse.ok("Payment settings updated",
                adminPaymentService.updatePaymentSettings(principal.getId(), dto, httpRequest.getRemoteAddr())));
    }
}
