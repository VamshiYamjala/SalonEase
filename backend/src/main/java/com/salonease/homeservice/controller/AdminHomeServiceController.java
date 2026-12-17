package com.salonease.homeservice.controller;

import com.salonease.common.ApiResponse;
import com.salonease.exception.ConflictException;
import com.salonease.exception.ResourceNotFoundException;
import com.salonease.homeservice.dto.ServiceAreaResponse;
import com.salonease.homeservice.entity.ServiceArea;
import com.salonease.homeservice.repository.ServiceAreaRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/admin/home-service/areas")
@PreAuthorize("hasRole('ADMIN')")
public class AdminHomeServiceController {

    private final ServiceAreaRepository areaRepository;

    public AdminHomeServiceController(ServiceAreaRepository areaRepository) {
        this.areaRepository = areaRepository;
    }

    public record ServiceAreaRequest(
            @NotBlank @Size(max = 120) String areaName,
            @NotBlank @Size(max = 100) String city,
            @NotBlank @Size(max = 20) String postalCode,
            @NotNull @DecimalMin("0.00") BigDecimal baseCharge,
            @NotNull @DecimalMin("0.00") BigDecimal minBookingAmount,
            @Min(0) int travelBufferMinutes,
            Boolean active
    ) {
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ServiceAreaResponse>>> listAllAreas() {
        return ResponseEntity.ok(ApiResponse.ok(
                areaRepository.findAllByOrderByCityAscAreaNameAsc().stream()
                        .map(ServiceAreaResponse::from)
                        .toList()));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ServiceAreaResponse>> createArea(
            @Valid @RequestBody ServiceAreaRequest request) {
        ServiceArea area = new ServiceArea();
        applyFields(area, request);
        try {
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(ApiResponse.ok("Service area added", ServiceAreaResponse.from(areaRepository.save(area))));
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("AREA_ALREADY_EXISTS", "This service area and postal code already exist");
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ServiceAreaResponse>> updateArea(
            @PathVariable Long id,
            @Valid @RequestBody ServiceAreaRequest request) {
        ServiceArea area = areaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("AREA_NOT_FOUND", "Service area not found"));
        applyFields(area, request);
        return ResponseEntity.ok(ApiResponse.ok("Service area updated",
                ServiceAreaResponse.from(areaRepository.save(area))));
    }

    private static void applyFields(ServiceArea area, ServiceAreaRequest req) {
        area.setAreaName(req.areaName().trim());
        area.setCity(req.city().trim());
        area.setPostalCode(req.postalCode().trim());
        area.setBaseCharge(req.baseCharge());
        area.setMinBookingAmount(req.minBookingAmount());
        area.setTravelBufferMinutes(req.travelBufferMinutes());
        area.setActive(req.active() == null || req.active());
    }
}
