package com.salonease.staff.controller;

import com.salonease.common.ApiResponse;
import com.salonease.staff.dto.StaffResponse;
import com.salonease.staff.service.StaffService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/staff")
public class StaffController {

    private final StaffService staffService;

    public StaffController(StaffService staffService) {
        this.staffService = staffService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<StaffResponse>>> listStaff(
            @RequestParam(required = false) List<Long> serviceIds,
            @RequestParam(required = false) Long serviceId,
            @RequestParam(defaultValue = "false") boolean homeServiceOnly) {
        List<Long> required = (serviceIds != null && !serviceIds.isEmpty())
                ? serviceIds
                : (serviceId != null ? List.of(serviceId) : List.of());
        return ResponseEntity.ok(ApiResponse.ok(staffService.listStaff(false, required, homeServiceOnly)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<StaffResponse>> getStaff(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(staffService.getPublicStaff(id)));
    }
}
