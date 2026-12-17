package com.salonease.payment.entity;

public enum PaymentStatus {
    NOT_PAID,
    UNDER_REVIEW,
    ADVANCE_PAID,
    PARTIALLY_PAID,
    FULLY_PAID,
    REJECTED,
    REFUND_PENDING,
    REFUNDED,
    NON_REFUNDABLE
}
