package com.salonease.schedule.service;

import com.salonease.schedule.entity.StaffDayLock;
import com.salonease.schedule.repository.StaffDayLockRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
public class StaffDayLockService {

    private final StaffDayLockRepository lockRepository;
    private final StaffDayLockHelper lockHelper;

    public StaffDayLockService(StaffDayLockRepository lockRepository,
                               StaffDayLockHelper lockHelper) {
        this.lockRepository = lockRepository;
        this.lockHelper = lockHelper;
    }

    /**
     * Acquires a pessimistic database write lock (SELECT ... FOR UPDATE) for the given
     * stylist and salon local date, serializing competing booking hold attempts.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public StaffDayLock acquireDayLock(Long staffId, LocalDate lockDate) {
        return lockRepository.findForUpdate(staffId, lockDate)
                .orElseGet(() -> {
                    try {
                        lockHelper.insertLockRow(staffId, lockDate);
                    } catch (DataIntegrityViolationException ignored) {
                        // Inner REQUIRES_NEW rolled back cleanly; concurrent thread inserted first.
                    }
                    return lockRepository.findForUpdate(staffId, lockDate)
                            .orElseThrow(() -> new IllegalStateException(
                                    "Failed to acquire staff_day_lock for staff " + staffId + " on " + lockDate));
                });
    }
}
