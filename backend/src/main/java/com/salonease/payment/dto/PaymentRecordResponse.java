package com.salonease.payment.dto;

import com.salonease.payment.entity.Payment;
import com.salonease.payment.entity.PaymentMethod;
import com.salonease.payment.entity.PaymentRecordStatus;
import com.salonease.payment.entity.PaymentType;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentRecordResponse(
        Long id,
        Long bookingId,
        String bookingReference,
        Long paymentAttemptId,
        PaymentType paymentType,
        BigDecimal amount,
        PaymentMethod method,
        String transactionReference,
        PaymentRecordStatus status,
        String receiptNumber,
        Instant receivedAt,
        String notes
) {
    public static PaymentRecordResponse from(Payment p) {
        return new PaymentRecordResponse(
                p.getId(),
                p.getBooking().getId(),
                p.getBooking().getBookingReference(),
                p.getPaymentAttempt() == null ? null : p.getPaymentAttempt().getId(),
                p.getPaymentType(),
                p.getAmount(),
                p.getMethod(),
                p.getTransactionReference(),
                p.getStatus(),
                p.getReceiptNumber(),
                p.getReceivedAt(),
                p.getNotes()
        );
    }
}
