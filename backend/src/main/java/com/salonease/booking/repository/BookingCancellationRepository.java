package com.salonease.booking.repository;

import com.salonease.booking.entity.BookingCancellation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface BookingCancellationRepository extends JpaRepository<BookingCancellation, Long> {
    @Query("""
            SELECT c FROM BookingCancellation c
            JOIN FETCH c.booking b
            JOIN FETCH b.customer
            JOIN FETCH c.requestedBy
            ORDER BY c.createdAt DESC
            """)
    List<BookingCancellation> findAllWithDetails();

    Optional<BookingCancellation> findTopByBookingIdOrderByCreatedAtDesc(Long bookingId);
}
