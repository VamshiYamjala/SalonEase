package com.salonease.staff.controller;

import com.salonease.common.ApiResponse;
import com.salonease.staff.dto.*;
import com.salonease.staff.service.StaffService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/staff")
@PreAuthorize("hasRole('ADMIN')")
public class AdminStaffController {

    private final StaffService staffService;

    public AdminStaffController(StaffService staffService) {
        this.staffService = staffService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<StaffResponse>>> listAllStaff() {
        return ResponseEntity.ok(ApiResponse.ok(staffService.listStaff(true, List.of(), false)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<StaffResponse>> createStaff(@Valid @RequestBody CreateStaffRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Stylist added", staffService.createStaff(request)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<StaffResponse>> updateStaff(
            @PathVariable Long id,
            @Valid @RequestBody UpdateStaffRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Stylist updated", staffService.updateStaff(id, request)));
    }

    @GetMapping("/{id}/schedule")
    public ResponseEntity<ApiResponse<List<StaffScheduleDayDto>>> getSchedule(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(staffService.getSchedule(id)));
    }

    @PutMapping("/{id}/schedule")
    public ResponseEntity<ApiResponse<List<StaffScheduleDayDto>>> updateSchedule(
            @PathVariable Long id,
            @Valid @RequestBody UpdateStaffScheduleRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Schedule updated", staffService.updateSchedule(id, request)));
    }

    @GetMapping("/{id}/leaves")
    public ResponseEntity<ApiResponse<List<StaffLeaveResponse>>> getLeaves(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(staffService.getLeaves(id)));
    }

    @PostMapping("/{id}/leaves")
    public ResponseEntity<ApiResponse<StaffLeaveResponse>> addLeave(
            @PathVariable Long id,
            @Valid @RequestBody StaffLeaveRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Leave recorded", staffService.addLeave(id, request)));
    }

    @DeleteMapping("/{id}/leaves/{leaveId}")
    public ResponseEntity<ApiResponse<Void>> removeLeave(
            @PathVariable Long id,
            @PathVariable Long leaveId) {
        staffService.removeLeave(id, leaveId);
        return ResponseEntity.ok(ApiResponse.ok("Leave removed", null));
    }
}
