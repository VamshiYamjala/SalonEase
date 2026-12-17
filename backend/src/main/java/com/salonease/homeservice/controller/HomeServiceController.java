package com.salonease.homeservice.controller;

import com.salonease.common.ApiResponse;
import com.salonease.exception.ResourceNotFoundException;
import com.salonease.homeservice.dto.ServiceAreaResponse;
import com.salonease.homeservice.entity.ServiceArea;
import com.salonease.homeservice.repository.ServiceAreaRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/home-service")
public class HomeServiceController {

    private final ServiceAreaRepository serviceAreaRepository;

    public HomeServiceController(ServiceAreaRepository serviceAreaRepository) {
        this.serviceAreaRepository = serviceAreaRepository;
    }

    @GetMapping("/areas")
    public ResponseEntity<ApiResponse<List<ServiceAreaResponse>>> listActiveAreas() {
        List<ServiceAreaResponse> areas = serviceAreaRepository.findAllByActiveTrueOrderByCityAscAreaNameAsc()
                .stream()
                .map(ServiceAreaResponse::from)
                .toList();
        return ResponseEntity.ok(ApiResponse.ok(areas));
    }

    @GetMapping("/charges")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getChargesForArea(@RequestParam Long areaId) {
        ServiceArea area = serviceAreaRepository.findByIdAndActiveTrue(areaId)
                .orElseThrow(() -> new ResourceNotFoundException("AREA_NOT_SUPPORTED",
                        "Home service is not supported in the selected area"));
        return ResponseEntity.ok(ApiResponse.ok(Map.of(
                "areaId", area.getId(),
                "areaName", area.getAreaName(),
                "city", area.getCity(),
                "baseCharge", area.getBaseCharge(),
                "minBookingAmount", area.getMinBookingAmount(),
                "travelBufferMinutes", area.getTravelBufferMinutes()
        )));
    }
}
