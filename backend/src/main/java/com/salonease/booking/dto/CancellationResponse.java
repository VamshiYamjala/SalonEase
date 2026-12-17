package com.salonease.booking.dto;

import com.salonease.booking.entity.BookingCancellation;
import com.salonease.booking.entity.CancellationStatus;
import com.salonease.payment.entity.Refund;
import com.salonease.payment.entity.RefundStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record CancellationResponse(
        Long id,
        Long bookingId,
        String bookingReference,
        String customerName,
        String requestedByName,
        String reason,
        boolean policyRefundEligible,
        BigDecimal calculatedRefundAmount,
        CancellationStatus status,
        RefundStatus refundStatus,
        String externalRefundReference,
        String reviewNotes,
        Instant createdAt,
        Instant reviewedAt
) {
    public static CancellationResponse from(BookingCancellation c, Refund refund) {
        return new CancellationResponse(
                c.getId(),
                c.getBooking().getId(),
                c.getBooking().getBookingReference(),
                c.getBooking().getCustomer().getFullName(),
                c.getRequestedBy().getFullName(),
                c.getReason(),
                c.isPolicyRefundEligible(),
                c.getCalculatedRefundAmount(),
                c.getStatus(),
                refund != null ? refund.getStatus() : RefundStatus.NOT_APPLICABLE,
                refund != null ? refund.getExternalRefundReference() : null,
                c.getReviewNotes(),
                c.getCreatedAt(),
                c.getReviewedAt()
        );
    }
}
