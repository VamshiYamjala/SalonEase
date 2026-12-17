package com.salonease.booking.repository;

import com.salonease.booking.entity.BookingStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BookingStatusHistoryRepository extends JpaRepository<BookingStatusHistory, Long> {
    List<BookingStatusHistory> findAllByBookingIdOrderByCreatedAtAsc(Long bookingId);
}
