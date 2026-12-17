package com.salonease.staff.repository;

import com.salonease.staff.entity.StaffSchedule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StaffScheduleRepository extends JpaRepository<StaffSchedule, Long> {
    List<StaffSchedule> findAllByStaffIdOrderByDayOfWeekAsc(Long staffId);

    Optional<StaffSchedule> findByStaffIdAndDayOfWeek(Long staffId, byte dayOfWeek);
}
