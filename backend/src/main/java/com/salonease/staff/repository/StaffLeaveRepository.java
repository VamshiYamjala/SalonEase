package com.salonease.staff.repository;

import com.salonease.staff.entity.StaffLeave;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface StaffLeaveRepository extends JpaRepository<StaffLeave, Long> {
    List<StaffLeave> findAllByStaffIdOrderByLeaveDateAsc(Long staffId);

    List<StaffLeave> findAllByStaffIdAndLeaveDate(Long staffId, LocalDate leaveDate);
}
