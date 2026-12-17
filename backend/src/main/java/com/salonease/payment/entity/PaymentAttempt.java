package com.salonease.payment.entity;

import com.salonease.booking.entity.Booking;
import com.salonease.common.BaseEntity;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "payment_attempts")
public class PaymentAttempt extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @Column(name = "attempt_reference", nullable = false, unique = true, length = 60)
    private String attemptReference;

    @Column(name = "merchant_upi_id_snapshot", nullable = false, length = 120)
    private String merchantUpiIdSnapshot;

    @Column(name = "merchant_name_snapshot", nullable = false, length = 120)
    private String merchantNameSnapshot;

    @Column(name = "expected_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal expectedAmount;

    @Column(name = "upi_uri", nullable = false, length = 600)
    private String upiUri;

    @Column(name = "transaction_reference", length = 120)
    private String transactionReference;

    @Column(name = "normalized_transaction_reference", unique = true, length = 120)
    private String normalizedTransactionReference;

    @Column(name = "customer_paid_at")
    private Instant customerPaidAt;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private PaymentAttemptStatus status;

    @Column(name = "evidence_path", length = 500)
    private String evidencePath;

    public Long getId() {
        return id;
    }

    public Booking getBooking() {
        return booking;
    }

    public void setBooking(Booking booking) {
        this.booking = booking;
    }

    public String getAttemptReference() {
        return attemptReference;
    }

    public void setAttemptReference(String attemptReference) {
        this.attemptReference = attemptReference;
    }

    public String getMerchantUpiIdSnapshot() {
        return merchantUpiIdSnapshot;
    }

    public void setMerchantUpiIdSnapshot(String merchantUpiIdSnapshot) {
        this.merchantUpiIdSnapshot = merchantUpiIdSnapshot;
    }

    public String getMerchantNameSnapshot() {
        return merchantNameSnapshot;
    }

    public void setMerchantNameSnapshot(String merchantNameSnapshot) {
        this.merchantNameSnapshot = merchantNameSnapshot;
    }

    public BigDecimal getExpectedAmount() {
        return expectedAmount;
    }

    public void setExpectedAmount(BigDecimal expectedAmount) {
        this.expectedAmount = expectedAmount;
    }

    public String getUpiUri() {
        return upiUri;
    }

    public void setUpiUri(String upiUri) {
        this.upiUri = upiUri;
    }

    public String getTransactionReference() {
        return transactionReference;
    }

    public void setTransactionReference(String transactionReference) {
        this.transactionReference = transactionReference;
    }

    public String getNormalizedTransactionReference() {
        return normalizedTransactionReference;
    }

    public void setNormalizedTransactionReference(String normalizedTransactionReference) {
        this.normalizedTransactionReference = normalizedTransactionReference;
    }

    public Instant getCustomerPaidAt() {
        return customerPaidAt;
    }

    public void setCustomerPaidAt(Instant customerPaidAt) {
        this.customerPaidAt = customerPaidAt;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(Instant submittedAt) {
        this.submittedAt = submittedAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    public PaymentAttemptStatus getStatus() {
        return status;
    }

    public void setStatus(PaymentAttemptStatus status) {
        this.status = status;
    }

    public String getEvidencePath() {
        return evidencePath;
    }

    public void setEvidencePath(String evidencePath) {
        this.evidencePath = evidencePath;
    }
}
