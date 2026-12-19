package com.salonease.security;

import com.salonease.config.CorsConfig;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseCookie;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.cors.CorsConfiguration;

import static org.assertj.core.api.Assertions.assertThat;

class CookieUtilAndCorsTest {

    @Test
    void cookieUtilHonorsProductionSameSiteNoneAndSecureFlags() {
        CookieUtil util = new CookieUtil();
        ReflectionTestUtils.setField(util, "secureCookie", true);
        ReflectionTestUtils.setField(util, "sameSite", "None");

        ResponseCookie cookie = util.createRefreshTokenCookie("raw-token-value", 3600);
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.isSecure()).isTrue();
        assertThat(cookie.getSameSite()).isEqualTo("None");
        assertThat(cookie.getPath()).isEqualTo("/api/auth");

        ResponseCookie cleared = util.clearRefreshTokenCookie();
        assertThat(cleared.isSecure()).isTrue();
        assertThat(cleared.getSameSite()).isEqualTo("None");
        assertThat(cleared.getMaxAge().getSeconds()).isZero();
    }

    @Test
    void corsConfigNormalizesTrailingSlashesAndMultipleOrigins() {
        CorsConfig cors = new CorsConfig();
        ReflectionTestUtils.setField(cors, "frontendUrl",
                "https://salonease-web.onrender.com/, https://salonease.com/ ");

        CorsConfiguration cfg = cors.corsConfigurationSource()
                .getCorsConfiguration(new MockHttpServletRequest("GET", "/api/services"));

        assertThat(cfg).isNotNull();
        assertThat(cfg.getAllowedOrigins())
                .containsExactly("https://salonease-web.onrender.com", "https://salonease.com");
        assertThat(cfg.getAllowCredentials()).isTrue();
    }
}
