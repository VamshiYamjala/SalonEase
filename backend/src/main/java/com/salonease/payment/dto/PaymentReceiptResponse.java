package com.salonease.payment.dto;

import com.salonease.booking.entity.Booking;
import com.salonease.booking.entity.BookingType;
import com.salonease.payment.entity.Payment;
import com.salonease.payment.entity.PaymentMethod;
import com.salonease.payment.entity.PaymentStatus;
import com.salonease.payment.entity.PaymentType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record PaymentReceiptResponse(
        Long paymentId,
        String receiptNumber,
        PaymentType paymentType,
        PaymentMethod method,
        BigDecimal paymentAmount,
        String transactionReference,
        Instant receivedAt,
        String salonName,
        String salonAddress,
        String salonPhone,
        Long bookingId,
        String bookingReference,
        BookingType bookingType,
        Instant appointmentStart,
        String customerName,
        String customerEmail,
        String stylistName,
        List<LineItem> items,
        BigDecimal subtotal,
        BigDecimal homeServiceFee,
        BigDecimal discountAmount,
        BigDecimal totalAmount,
        BigDecimal advancePaid,
        BigDecimal balanceDue,
        PaymentStatus bookingPaymentStatus
) {
    public record LineItem(String serviceName, int durationMinutes, BigDecimal price) {
    }

    public static PaymentReceiptResponse from(Payment p,
                                              Booking b,
                                              String salonName,
                                              String salonAddress,
                                              String salonPhone) {
        List<LineItem> items = b.getServices().stream()
                .map(s -> new LineItem(s.getServiceNameSnapshot(), s.getDurationSnapshot(), s.getTotalPrice()))
                .toList();

        return new PaymentReceiptResponse(
                p.getId(),
                p.getReceiptNumber(),
                p.getPaymentType(),
                p.getMethod(),
                p.getAmount(),
                p.getTransactionReference(),
                p.getReceivedAt(),
                salonName,
                salonAddress,
                salonPhone,
                b.getId(),
                b.getBookingReference(),
                b.getBookingType(),
                b.getAppointmentStart(),
                b.getCustomer().getFullName(),
                b.getCustomer().getEmail(),
                b.getStylist().getDisplayName(),
                items,
                b.getSubtotal(),
                b.getHomeServiceFee(),
                b.getDiscountAmount(),
                b.getTotalAmount(),
                b.getAdvancePaid(),
                b.getBalanceDue(),
                b.getPaymentStatus()
        );
    }
}
