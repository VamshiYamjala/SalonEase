package com.salonease.security;

import com.salonease.exception.TooManyRequestsException;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RateLimitingServiceTest {

    @Test
    void blocksRequestsExceedingWindowLimit() {
        RateLimitingService service = new RateLimitingService();
        for (int i = 0; i < 3; i++) {
            assertThatCode(() -> service.checkAllowed("login", "user@example.com", 3, Duration.ofMinutes(5)))
                    .doesNotThrowAnyException();
        }

        assertThatThrownBy(() -> service.checkAllowed("login", "user@example.com", 3, Duration.ofMinutes(5)))
                .isInstanceOf(TooManyRequestsException.class);
    }
}
