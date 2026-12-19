package com.salonease.common;

import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/public")
public class HealthController {

    private final JdbcTemplate jdbcTemplate;

    public HealthController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping({"/health", "/health/"})
    public ResponseEntity<ApiResponse<Map<String, Object>>> health() {
        Integer dbCheck = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("service", "salonease-backend");
        payload.put("status", "UP");
        payload.put("database", dbCheck != null && dbCheck == 1 ? "CONNECTED" : "UNKNOWN");
        payload.put("timestamp", Instant.now());
        return ResponseEntity.ok(ApiResponse.ok("SalonEase backend is healthy", payload));
    }
}
