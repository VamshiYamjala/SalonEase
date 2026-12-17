package com.salonease.booking.scheduler;

import com.salonease.booking.entity.BookingStatus;
import com.salonease.booking.repository.BookingRepository;
import com.salonease.booking.service.BookingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Component
public class BookingHoldExpiryScheduler {

    private static final Logger log = LoggerFactory.getLogger(BookingHoldExpiryScheduler.class);

    private final BookingRepository bookingRepository;
    private final BookingService bookingService;

    public BookingHoldExpiryScheduler(BookingRepository bookingRepository,
                                      BookingService bookingService) {
        this.bookingRepository = bookingRepository;
        this.bookingService = bookingService;
    }

    @Scheduled(fixedDelay = 30_000)
    public void expireUnpaidHolds() {
        List<Long> expiredIds = bookingRepository.findExpiredHoldIds(BookingStatus.PAYMENT_REQUIRED, Instant.now());
        for (Long id : expiredIds) {
            try {
                bookingService.expireUnpaidHold(id);
            } catch (Exception ex) {
                log.warn("Error expiring unpaid hold {}: {}", id, ex.getMessage());
            }
        }
    }
}
