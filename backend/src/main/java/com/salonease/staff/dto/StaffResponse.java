package com.salonease.staff.dto;

import com.salonease.staff.entity.StaffProfile;

import java.util.Comparator;
import java.util.List;

public record StaffResponse(
        Long id,
        Long userId,
        String displayName,
        String title,
        String bio,
        int experienceYears,
        String avatarUrl,
        boolean homeServiceEnabled,
        boolean active,
        List<ServiceSummary> services
) {
    public record ServiceSummary(Long id, String name, int durationMinutes) {
    }

    public static StaffResponse from(StaffProfile sp) {
        List<ServiceSummary> summaries = sp.getServices().stream()
                .filter(s -> s.isActive())
                .sorted(Comparator.comparing(s -> s.getName()))
                .map(s -> new ServiceSummary(s.getId(), s.getName(), s.getDurationMinutes()))
                .toList();

        return new StaffResponse(
                sp.getId(),
                sp.getUser().getId(),
                sp.getDisplayName(),
                sp.getTitle(),
                sp.getBio(),
                sp.getExperienceYears(),
                sp.getAvatarUrl(),
                sp.isHomeServiceEnabled(),
                sp.isActive(),
                summaries
        );
    }
}
