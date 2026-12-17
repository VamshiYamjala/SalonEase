package com.salonease.schedule.service;

import com.salonease.schedule.entity.StaffDayLock;
import com.salonease.schedule.repository.StaffDayLockRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Component
public class StaffDayLockHelper {

    private final StaffDayLockRepository lockRepository;

    public StaffDayLockHelper(StaffDayLockRepository lockRepository) {
        this.lockRepository = lockRepository;
    }

    /**
     * Inserts the (staffId, lockDate) row in an independent REQUIRES_NEW transaction.
     * Any unique constraint collision must propagate out of this boundary so the inner
     * transaction rolls back cleanly without tainting the caller's outer transaction.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void insertLockRow(Long staffId, LocalDate lockDate) {
        StaffDayLock lock = new StaffDayLock();
        lock.setStaffId(staffId);
        lock.setLockDate(lockDate);
        lockRepository.saveAndFlush(lock);
    }
}
