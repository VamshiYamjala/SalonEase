package com.salonease.auth.service;

import com.salonease.user.entity.Role;
import com.salonease.user.entity.RoleName;
import com.salonease.user.entity.User;
import com.salonease.user.repository.RoleRepository;
import com.salonease.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Set;

/**
 * Provisions the initial ADMIN user from environment configuration when no account
 * with the configured admin email exists yet. Never logs or hardcodes credentials.
 */
@Component
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${salonease.admin-bootstrap.name:}")
    private String adminName;

    @Value("${salonease.admin-bootstrap.email:}")
    private String adminEmail;

    @Value("${salonease.admin-bootstrap.phone:}")
    private String adminPhone;

    @Value("${salonease.admin-bootstrap.password:}")
    private String adminPassword;

    public AdminBootstrapRunner(UserRepository userRepository,
                                RoleRepository roleRepository,
                                PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (adminEmail == null || adminEmail.isBlank() || adminPassword == null || adminPassword.isBlank()) {
            return;
        }
        if ("change-this-strong-admin-password".equals(adminPassword.trim()) || adminPassword.trim().length() < 8) {
            log.warn("Skipping admin bootstrap: SALONEASE_ADMIN_PASSWORD is too weak or uses placeholder value.");
            return;
        }

        String normalizedEmail = adminEmail.trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            return;
        }

        Role adminRole = roleRepository.findByName(RoleName.ADMIN)
                .orElseThrow(() -> new IllegalStateException("ADMIN role not initialized"));

        User admin = new User();
        admin.setFullName((adminName == null || adminName.isBlank()) ? "SalonEase Administrator" : adminName.trim());
        admin.setEmail(normalizedEmail);
        admin.setPhone((adminPhone == null || adminPhone.isBlank()) ? "+919000000000" : adminPhone.trim());
        admin.setPasswordHash(passwordEncoder.encode(adminPassword));
        admin.setEmailVerified(true);
        admin.setActive(true);
        admin.setRoles(Set.of(adminRole));

        userRepository.save(admin);
        log.info("Bootstrapped initial ADMIN user for {}", normalizedEmail);
    }
}
