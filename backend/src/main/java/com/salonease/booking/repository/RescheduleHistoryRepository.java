package com.salonease.booking.repository;

import com.salonease.booking.entity.RescheduleHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RescheduleHistoryRepository extends JpaRepository<RescheduleHistory, Long> {
    List<RescheduleHistory> findAllByBookingIdOrderByCreatedAtAsc(Long bookingId);
}
