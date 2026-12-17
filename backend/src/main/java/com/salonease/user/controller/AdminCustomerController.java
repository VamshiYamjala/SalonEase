package com.salonease.user.controller;

import com.salonease.common.ApiResponse;
import com.salonease.user.entity.RoleName;
import com.salonease.user.entity.User;
import com.salonease.user.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/admin/customers")
@PreAuthorize("hasRole('ADMIN')")
public class AdminCustomerController {

    private final UserRepository userRepository;

    public AdminCustomerController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public record CustomerSummary(
            Long id,
            String fullName,
            String email,
            String phone,
            boolean emailVerified,
            boolean active,
            Instant createdAt
    ) {
        static CustomerSummary from(User u) {
            return new CustomerSummary(
                    u.getId(), u.getFullName(), u.getEmail(), u.getPhone(),
                    u.isEmailVerified(), u.isActive(), u.getCreatedAt());
        }
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<CustomerSummary>>> listCustomers() {
        List<CustomerSummary> customers = userRepository.findAll().stream()
                .filter(u -> u.getRoles().stream().anyMatch(r -> r.getName() == RoleName.CUSTOMER))
                .map(CustomerSummary::from)
                .toList();
        return ResponseEntity.ok(ApiResponse.ok(customers));
    }
}
