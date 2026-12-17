package com.salonease.security;

import com.salonease.user.entity.Role;
import com.salonease.user.entity.RoleName;
import com.salonease.user.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    @Test
    void generatesAndValidatesTokenClaims() {
        JwtProperties props = new JwtProperties();
        props.setSecret("0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef");
        props.setAccessExpirationMs(60_000);
        JwtService jwtService = new JwtService(props);

        Role role = new Role();
        role.setName(RoleName.CUSTOMER);

        User user = new User();
        user.setId(42L);
        user.setFullName("Asha Rao");
        user.setEmail("asha@example.com");
        user.setPasswordHash("hashed");
        user.setEmailVerified(true);
        user.setActive(true);
        user.setRoles(Set.of(role));

        String token = jwtService.generateAccessToken(new UserPrincipal(user));
        Claims claims = jwtService.parseAndValidate(token);

        assertThat(claims.getSubject()).isEqualTo("asha@example.com");
        assertThat(claims.get("uid", Long.class)).isEqualTo(42L);
        assertThat(claims.get("roles", java.util.List.class)).containsExactly("ROLE_CUSTOMER");
    }

    @Test
    void rejectsTamperedToken() {
        JwtProperties props = new JwtProperties();
        props.setSecret("0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef");
        JwtService jwtService = new JwtService(props);

        assertThatThrownBy(() -> jwtService.parseAndValidate("invalid.jwt.token"))
                .isInstanceOf(JwtException.class);
    }
}
