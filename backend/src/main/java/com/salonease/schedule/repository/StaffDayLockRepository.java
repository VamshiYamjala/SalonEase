package com.salonease.schedule.repository;

import com.salonease.schedule.entity.StaffDayLock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;

public interface StaffDayLockRepository extends JpaRepository<StaffDayLock, Long> {

    boolean existsByStaffIdAndLockDate(Long staffId, LocalDate lockDate);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT l FROM StaffDayLock l WHERE l.staffId = :staffId AND l.lockDate = :lockDate")
    Optional<StaffDayLock> findForUpdate(@Param("staffId") Long staffId, @Param("lockDate") LocalDate lockDate);
}
