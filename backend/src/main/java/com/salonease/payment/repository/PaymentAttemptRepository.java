package com.salonease.payment.repository;

import com.salonease.payment.entity.PaymentAttempt;
import com.salonease.payment.entity.PaymentAttemptStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface PaymentAttemptRepository extends JpaRepository<PaymentAttempt, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT pa FROM PaymentAttempt pa WHERE pa.id = :id")
    Optional<PaymentAttempt> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            SELECT pa FROM PaymentAttempt pa
            JOIN FETCH pa.booking b
            JOIN FETCH b.customer c
            JOIN FETCH b.stylist st
            LEFT JOIN FETCH b.services
            WHERE pa.id = :id
            """)
    Optional<PaymentAttempt> findByIdWithBookingDetails(@Param("id") Long id);

    @Query("""
            SELECT DISTINCT pa FROM PaymentAttempt pa
            JOIN FETCH pa.booking b
            JOIN FETCH b.customer c
            JOIN FETCH b.stylist st
            LEFT JOIN FETCH b.services
            WHERE pa.status = :status
            ORDER BY pa.submittedAt ASC, pa.createdAt ASC
            """)
    List<PaymentAttempt> findAllByStatusWithDetails(@Param("status") PaymentAttemptStatus status);

    @Query("""
            SELECT DISTINCT pa FROM PaymentAttempt pa
            JOIN FETCH pa.booking b
            JOIN FETCH b.customer c
            JOIN FETCH b.stylist st
            WHERE pa.status IN :statuses
            ORDER BY pa.updatedAt DESC
            """)
    List<PaymentAttempt> findAllByStatusInWithDetails(@Param("statuses") List<PaymentAttemptStatus> statuses);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT pa FROM PaymentAttempt pa WHERE pa.booking.id = :bookingId AND pa.status = :status ORDER BY pa.createdAt DESC")
    List<PaymentAttempt> findActiveByBookingIdAndStatusForUpdate(
            @Param("bookingId") Long bookingId,
            @Param("status") PaymentAttemptStatus status);

    Optional<PaymentAttempt> findTopByBookingIdAndStatusOrderByCreatedAtDesc(
            Long bookingId, PaymentAttemptStatus status);

    List<PaymentAttempt> findAllByBookingIdOrderByCreatedAtDesc(Long bookingId);

    List<PaymentAttempt> findAllByBookingCustomerIdOrderByCreatedAtDesc(Long customerId);

    long countByBookingId(Long bookingId);

    boolean existsByNormalizedTransactionReference(String normalizedTransactionReference);

    @Modifying
    @Query("UPDATE PaymentAttempt pa SET pa.status = 'EXPIRED' WHERE pa.booking.id = :bookingId AND pa.status = 'CREATED'")
    int expireCreatedAttemptsForBooking(@Param("bookingId") Long bookingId);

    @Query("SELECT pa FROM PaymentAttempt pa WHERE pa.status = 'UNDER_REVIEW' AND pa.submittedAt <= :cutoff")
    List<PaymentAttempt> findOverdueUnderReview(@Param("cutoff") Instant cutoff);
}
