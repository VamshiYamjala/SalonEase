package com.salonease.payment.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "salon_payment_settings")
public class SalonPaymentSettings {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "merchant_upi_id", nullable = false, length = 120)
    private String merchantUpiId;

    @Column(name = "merchant_display_name", nullable = false, length = 120)
    private String merchantDisplayName;

    @Column(name = "advance_percentage", nullable = false, precision = 5, scale = 2)
    private BigDecimal advancePercentage = new BigDecimal("20.00");

    @Column(name = "minimum_advance_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal minimumAdvanceAmount = new BigDecimal("50.00");

    @Column(name = "payment_instructions", columnDefinition = "TEXT")
    private String paymentInstructions;

    @Column(name = "review_escalation_minutes", nullable = false)
    private int reviewEscalationMinutes = 30;

    @Column(name = "max_payment_retries", nullable = false)
    private int maxPaymentRetries = 3;

    @Column(name = "hold_duration_minutes", nullable = false)
    private int holdDurationMinutes = 5;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    @Column(name = "updated_by")
    private Long updatedBy;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public Long getId() {
        return id;
    }

    public String getMerchantUpiId() {
        return merchantUpiId;
    }

    public void setMerchantUpiId(String merchantUpiId) {
        this.merchantUpiId = merchantUpiId;
    }

    public String getMerchantDisplayName() {
        return merchantDisplayName;
    }

    public void setMerchantDisplayName(String merchantDisplayName) {
        this.merchantDisplayName = merchantDisplayName;
    }

    public BigDecimal getAdvancePercentage() {
        return advancePercentage;
    }

    public void setAdvancePercentage(BigDecimal advancePercentage) {
        this.advancePercentage = advancePercentage;
    }

    public BigDecimal getMinimumAdvanceAmount() {
        return minimumAdvanceAmount;
    }

    public void setMinimumAdvanceAmount(BigDecimal minimumAdvanceAmount) {
        this.minimumAdvanceAmount = minimumAdvanceAmount;
    }

    public String getPaymentInstructions() {
        return paymentInstructions;
    }

    public void setPaymentInstructions(String paymentInstructions) {
        this.paymentInstructions = paymentInstructions;
    }

    public int getReviewEscalationMinutes() {
        return reviewEscalationMinutes;
    }

    public void setReviewEscalationMinutes(int reviewEscalationMinutes) {
        this.reviewEscalationMinutes = reviewEscalationMinutes;
    }

    public int getMaxPaymentRetries() {
        return maxPaymentRetries;
    }

    public void setMaxPaymentRetries(int maxPaymentRetries) {
        this.maxPaymentRetries = maxPaymentRetries;
    }

    public int getHoldDurationMinutes() {
        return holdDurationMinutes;
    }

    public void setHoldDurationMinutes(int holdDurationMinutes) {
        this.holdDurationMinutes = holdDurationMinutes;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Long getUpdatedBy() {
        return updatedBy;
    }

    public void setUpdatedBy(Long updatedBy) {
        this.updatedBy = updatedBy;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
