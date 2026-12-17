package com.salonease.auth.dto;

import com.salonease.user.entity.User;

import java.util.List;

public record UserSummaryResponse(
        Long id,
        String fullName,
        String email,
        String phone,
        boolean emailVerified,
        List<String> roles
) {
    public static UserSummaryResponse from(User user) {
        List<String> roleNames = user.getRoles().stream()
                .map(r -> r.getName().name())
                .sorted()
                .toList();
        return new UserSummaryResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.isEmailVerified(),
                roleNames
        );
    }
}
