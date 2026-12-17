package com.salonease.staff.service;

import com.salonease.exception.BadRequestException;
import com.salonease.exception.ConflictException;
import com.salonease.exception.ResourceNotFoundException;
import com.salonease.servicecatalog.entity.SalonService;
import com.salonease.servicecatalog.repository.SalonServiceRepository;
import com.salonease.staff.dto.*;
import com.salonease.staff.entity.StaffLeave;
import com.salonease.staff.entity.StaffProfile;
import com.salonease.staff.entity.StaffSchedule;
import com.salonease.staff.repository.StaffLeaveRepository;
import com.salonease.staff.repository.StaffProfileRepository;
import com.salonease.staff.repository.StaffScheduleRepository;
import com.salonease.user.entity.Role;
import com.salonease.user.entity.RoleName;
import com.salonease.user.entity.User;
import com.salonease.user.repository.RoleRepository;
import com.salonease.user.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class StaffService {

    private final StaffProfileRepository staffProfileRepository;
    private final StaffScheduleRepository staffScheduleRepository;
    private final StaffLeaveRepository staffLeaveRepository;
    private final SalonServiceRepository salonServiceRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public StaffService(StaffProfileRepository staffProfileRepository,
                        StaffScheduleRepository staffScheduleRepository,
                        StaffLeaveRepository staffLeaveRepository,
                        SalonServiceRepository salonServiceRepository,
                        UserRepository userRepository,
                        RoleRepository roleRepository,
                        PasswordEncoder passwordEncoder) {
        this.staffProfileRepository = staffProfileRepository;
        this.staffScheduleRepository = staffScheduleRepository;
        this.staffLeaveRepository = staffLeaveRepository;
        this.salonServiceRepository = salonServiceRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<StaffResponse> listStaff(boolean includeInactive,
                                         List<Long> requiredServiceIds,
                                         boolean homeServiceOnly) {
        List<StaffProfile> staff = staffProfileRepository.findAllWithDetails(!includeInactive, homeServiceOnly);
        if (requiredServiceIds != null && !requiredServiceIds.isEmpty()) {
            Set<Long> required = new HashSet<>(requiredServiceIds);
            staff = staff.stream()
                    .filter(sp -> {
                        Set<Long> offered = sp.getServices().stream()
                                .filter(SalonService::isActive)
                                .map(SalonService::getId)
                                .collect(Collectors.toSet());
                        return offered.containsAll(required);
                    })
                    .toList();
        }
        return staff.stream().map(StaffResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public StaffResponse getPublicStaff(Long id) {
        StaffProfile profile = staffProfileRepository.findByIdWithDetails(id)
                .filter(StaffProfile::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("STAFF_NOT_FOUND", "Stylist not found"));
        return StaffResponse.from(profile);
    }

    @Transactional
    public StaffResponse createStaff(CreateStaffRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("EMAIL_ALREADY_EXISTS", "A user with this email already exists");
        }

        Role staffRole = roleRepository.findByName(RoleName.STAFF)
                .orElseThrow(() -> new IllegalStateException("STAFF role not initialized"));

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(normalizedEmail);
        user.setPhone(request.phone().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setEmailVerified(true);
        user.setActive(true);
        user.setRoles(Set.of(staffRole));
        User savedUser = userRepository.save(user);

        StaffProfile profile = new StaffProfile();
        profile.setUser(savedUser);
        profile.setDisplayName(request.displayName().trim());
        profile.setTitle(trimOrNull(request.title()));
        profile.setBio(trimOrNull(request.bio()));
        profile.setExperienceYears(request.experienceYears() == null ? 0 : request.experienceYears());
        profile.setAvatarUrl(trimOrNull(request.avatarUrl()));
        profile.setHomeServiceEnabled(request.homeServiceEnabled() == null || request.homeServiceEnabled());
        profile.setActive(true);
        profile.setServices(resolveServices(request.serviceIds()));

        StaffProfile savedProfile = staffProfileRepository.save(profile);
        createDefaultSchedule(savedProfile);
        return StaffResponse.from(savedProfile);
    }

    @Transactional
    public StaffResponse updateStaff(Long id, UpdateStaffRequest request) {
        StaffProfile profile = staffProfileRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("STAFF_NOT_FOUND", "Stylist not found"));

        profile.setDisplayName(request.displayName().trim());
        profile.setTitle(trimOrNull(request.title()));
        profile.setBio(trimOrNull(request.bio()));
        if (request.experienceYears() != null) {
            profile.setExperienceYears(request.experienceYears());
        }
        profile.setAvatarUrl(trimOrNull(request.avatarUrl()));
        if (request.homeServiceEnabled() != null) {
            profile.setHomeServiceEnabled(request.homeServiceEnabled());
        }
        if (request.active() != null) {
            profile.setActive(request.active());
            profile.getUser().setActive(request.active());
        }
        if (request.serviceIds() != null) {
            profile.setServices(resolveServices(request.serviceIds()));
        }

        return StaffResponse.from(staffProfileRepository.save(profile));
    }

    @Transactional(readOnly = true)
    public List<StaffScheduleDayDto> getSchedule(Long staffId) {
        if (!staffProfileRepository.existsById(staffId)) {
            throw new ResourceNotFoundException("STAFF_NOT_FOUND", "Stylist not found");
        }
        return staffScheduleRepository.findAllByStaffIdOrderByDayOfWeekAsc(staffId).stream()
                .map(StaffScheduleDayDto::from)
                .toList();
    }

    @Transactional
    public List<StaffScheduleDayDto> updateSchedule(Long staffId, UpdateStaffScheduleRequest request) {
        StaffProfile profile = staffProfileRepository.findById(staffId)
                .orElseThrow(() -> new ResourceNotFoundException("STAFF_NOT_FOUND", "Stylist not found"));

        Set<Integer> seenDays = new HashSet<>();
        for (StaffScheduleDayDto day : request.days()) {
            if (!seenDays.add(day.dayOfWeek())) {
                throw new BadRequestException("DUPLICATE_SCHEDULE_DAY", "Duplicate day of week: " + day.dayOfWeek());
            }
            validateScheduleDay(day);

            StaffSchedule entity = staffScheduleRepository
                    .findByStaffIdAndDayOfWeek(staffId, (byte) day.dayOfWeek())
                    .orElseGet(StaffSchedule::new);
            entity.setStaff(profile);
            entity.setDayOfWeek((byte) day.dayOfWeek());
            entity.setWorkingDay(day.workingDay());
            if (day.workingDay()) {
                entity.setStartTime(day.startTime());
                entity.setEndTime(day.endTime());
                entity.setBreakStart(day.breakStart());
                entity.setBreakEnd(day.breakEnd());
            } else {
                entity.setStartTime(null);
                entity.setEndTime(null);
                entity.setBreakStart(null);
                entity.setBreakEnd(null);
            }
            staffScheduleRepository.save(entity);
        }

        return getSchedule(staffId);
    }

    @Transactional(readOnly = true)
    public List<StaffLeaveResponse> getLeaves(Long staffId) {
        if (!staffProfileRepository.existsById(staffId)) {
            throw new ResourceNotFoundException("STAFF_NOT_FOUND", "Stylist not found");
        }
        return staffLeaveRepository.findAllByStaffIdOrderByLeaveDateAsc(staffId).stream()
                .map(StaffLeaveResponse::from)
                .toList();
    }

    @Transactional
    public StaffLeaveResponse addLeave(Long staffId, StaffLeaveRequest request) {
        StaffProfile profile = staffProfileRepository.findById(staffId)
                .orElseThrow(() -> new ResourceNotFoundException("STAFF_NOT_FOUND", "Stylist not found"));

        if (!request.fullDay()) {
            if (request.startTime() == null || request.endTime() == null
                    || !request.startTime().isBefore(request.endTime())) {
                throw new BadRequestException("INVALID_LEAVE_HOURS",
                        "Partial-day leave requires valid start and end times");
            }
        }

        StaffLeave leave = new StaffLeave();
        leave.setStaff(profile);
        leave.setLeaveDate(request.leaveDate());
        leave.setFullDay(request.fullDay());
        leave.setStartTime(request.fullDay() ? null : request.startTime());
        leave.setEndTime(request.fullDay() ? null : request.endTime());
        leave.setReason(trimOrNull(request.reason()));
        return StaffLeaveResponse.from(staffLeaveRepository.save(leave));
    }

    @Transactional
    public void removeLeave(Long staffId, Long leaveId) {
        StaffLeave leave = staffLeaveRepository.findById(leaveId)
                .filter(l -> l.getStaff().getId().equals(staffId))
                .orElseThrow(() -> new ResourceNotFoundException("LEAVE_NOT_FOUND", "Leave entry not found"));
        staffLeaveRepository.delete(leave);
    }

    private Set<SalonService> resolveServices(List<Long> serviceIds) {
        if (serviceIds == null || serviceIds.isEmpty()) {
            return new HashSet<>();
        }
        List<SalonService> services = salonServiceRepository.findAllByIdInAndActiveTrue(serviceIds);
        if (services.size() != new HashSet<>(serviceIds).size()) {
            throw new BadRequestException("INVALID_SERVICE_SELECTION", "One or more selected services are invalid or inactive");
        }
        return new HashSet<>(services);
    }

    private void createDefaultSchedule(StaffProfile profile) {
        for (int day = 1; day <= 7; day++) {
            StaffSchedule schedule = new StaffSchedule();
            schedule.setStaff(profile);
            schedule.setDayOfWeek((byte) day);
            boolean working = day <= 6; // Mon-Sat default
            schedule.setWorkingDay(working);
            if (working) {
                schedule.setStartTime(LocalTime.of(9, 0));
                schedule.setEndTime(LocalTime.of(20, 0));
                schedule.setBreakStart(LocalTime.of(13, 0));
                schedule.setBreakEnd(LocalTime.of(14, 0));
            }
            staffScheduleRepository.save(schedule);
        }
    }

    private void validateScheduleDay(StaffScheduleDayDto day) {
        if (!day.workingDay()) {
            return;
        }
        if (day.startTime() == null || day.endTime() == null || !day.startTime().isBefore(day.endTime())) {
            throw new BadRequestException("INVALID_SCHEDULE_HOURS",
                    "Working day " + day.dayOfWeek() + " must have start time before end time");
        }
        if (day.breakStart() != null || day.breakEnd() != null) {
            if (day.breakStart() == null || day.breakEnd() == null
                    || !day.breakStart().isBefore(day.breakEnd())
                    || day.breakStart().isBefore(day.startTime())
                    || day.breakEnd().isAfter(day.endTime())) {
                throw new BadRequestException("INVALID_BREAK_HOURS",
                        "Break window on day " + day.dayOfWeek() + " must fall within working hours");
            }
        }
    }

    private static String trimOrNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
