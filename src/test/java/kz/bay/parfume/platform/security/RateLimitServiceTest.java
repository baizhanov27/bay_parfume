package kz.bay.parfume.platform.security;

import kz.bay.parfume.shared.exception.ApiException;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RateLimitServiceTest {

    private final RateLimitService rateLimitService = new RateLimitService();

    @Test
    void check_rejectsRequestsAfterLimitIsExceeded() {
        rateLimitService.check("login:127.0.0.1:admin@bay.kz", 2, Duration.ofMinutes(15), "limited");
        rateLimitService.check("login:127.0.0.1:admin@bay.kz", 2, Duration.ofMinutes(15), "limited");

        assertThatThrownBy(() -> rateLimitService.check("login:127.0.0.1:admin@bay.kz", 2, Duration.ofMinutes(15), "limited"))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("limited");
    }

    @Test
    void check_usesIndependentKeys() {
        rateLimitService.check("login:127.0.0.1:a@bay.kz", 1, Duration.ofMinutes(15), "limited");
        rateLimitService.check("login:127.0.0.1:b@bay.kz", 1, Duration.ofMinutes(15), "limited");

        assertThatThrownBy(() -> rateLimitService.check("login:127.0.0.1:a@bay.kz", 1, Duration.ofMinutes(15), "limited"))
                .isInstanceOf(ApiException.class);
    }
}
