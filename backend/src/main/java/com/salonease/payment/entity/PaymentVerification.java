package com.salonease.payment.entity;

import com.salonease.user.entity.User;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "payment_verifications")
public class PaymentVerification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_attempt_id", nullable = false, unique = true)
    private PaymentAttempt paymentAttempt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "admin_id", nullable = false)
    private User admin;

    @Enumerated(EnumType.STRING)
    @Column(name = "decision", nullable = false, length = 30)
    private PaymentVerificationDecision decision;

    @Column(name = "expected_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal expectedAmount;

    @Column(name = "actual_credited_amount", precision = 10, scale = 2)
    private BigDecimal actualCreditedAmount;

    @Column(name = "verification_notes", length = 500)
    private String verificationNotes;

    @Column(name = "rejection_reason", length = 120)
    private String rejectionReason;

    @Column(name = "verified_at", nullable = false)
    private Instant verifiedAt;

    @PrePersist
    void prePersist() {
        if (verifiedAt == null) {
            verifiedAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public PaymentAttempt getPaymentAttempt() {
        return paymentAttempt;
    }

    public void setPaymentAttempt(PaymentAttempt paymentAttempt) {
        this.paymentAttempt = paymentAttempt;
    }

    public User getAdmin() {
        return admin;
    }

    public void setAdmin(User admin) {
        this.admin = admin;
    }

    public PaymentVerificationDecision getDecision() {
        return decision;
    }

    public void setDecision(PaymentVerificationDecision decision) {
        this.decision = decision;
    }

    public BigDecimal getExpectedAmount() {
        return expectedAmount;
    }

    public void setExpectedAmount(BigDecimal expectedAmount) {
        this.expectedAmount = expectedAmount;
    }

    public BigDecimal getActualCreditedAmount() {
        return actualCreditedAmount;
    }

    public void setActualCreditedAmount(BigDecimal actualCreditedAmount) {
        this.actualCreditedAmount = actualCreditedAmount;
    }

    public String getVerificationNotes() {
        return verificationNotes;
    }

    public void setVerificationNotes(String verificationNotes) {
        this.verificationNotes = verificationNotes;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public void setRejectionReason(String rejectionReason) {
        this.rejectionReason = rejectionReason;
    }

    public Instant getVerifiedAt() {
        return verifiedAt;
    }

    public void setVerifiedAt(Instant verifiedAt) {
        this.verifiedAt = verifiedAt;
    }
}
