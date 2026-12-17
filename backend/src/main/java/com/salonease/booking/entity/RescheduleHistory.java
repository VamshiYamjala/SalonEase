package com.salonease.booking.entity;

import com.salonease.user.entity.User;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "reschedule_history")
public class RescheduleHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @Column(name = "previous_start", nullable = false)
    private Instant previousStart;

    @Column(name = "previous_end", nullable = false)
    private Instant previousEnd;

    @Column(name = "new_start", nullable = false)
    private Instant newStart;

    @Column(name = "new_end", nullable = false)
    private Instant newEnd;

    @Column(name = "previous_stylist_id", nullable = false)
    private Long previousStylistId;

    @Column(name = "new_stylist_id", nullable = false)
    private Long newStylistId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rescheduled_by", nullable = false)
    private User rescheduledBy;

    @Column(name = "reason", length = 500)
    private String reason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void prePersist() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public Booking getBooking() {
        return booking;
    }

    public void setBooking(Booking booking) {
        this.booking = booking;
    }

    public Instant getPreviousStart() {
        return previousStart;
    }

    public void setPreviousStart(Instant previousStart) {
        this.previousStart = previousStart;
    }

    public Instant getPreviousEnd() {
        return previousEnd;
    }

    public void setPreviousEnd(Instant previousEnd) {
        this.previousEnd = previousEnd;
    }

    public Instant getNewStart() {
        return newStart;
    }

    public void setNewStart(Instant newStart) {
        this.newStart = newStart;
    }

    public Instant getNewEnd() {
        return newEnd;
    }

    public void setNewEnd(Instant newEnd) {
        this.newEnd = newEnd;
    }

    public Long getPreviousStylistId() {
        return previousStylistId;
    }

    public void setPreviousStylistId(Long previousStylistId) {
        this.previousStylistId = previousStylistId;
    }

    public Long getNewStylistId() {
        return newStylistId;
    }

    public void setNewStylistId(Long newStylistId) {
        this.newStylistId = newStylistId;
    }

    public User getRescheduledBy() {
        return rescheduledBy;
    }

    public void setRescheduledBy(User rescheduledBy) {
        this.rescheduledBy = rescheduledBy;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
