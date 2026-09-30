package kz.bay.parfume.platform.security;

import kz.bay.parfume.shared.exception.ApiException;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RateLimitServiceTest {

    @Test
    void telegramWindowDoesNotEvictLoginWindow() {
        java.time.Clock clock = org.mockito.Mockito.mock(java.time.Clock.class);
        var start = java.time.Instant.parse("2026-09-25T00:00:00Z");
        org.mockito.Mockito.when(clock.getZone()).thenReturn(java.time.ZoneOffset.UTC);
        org.mockito.Mockito.when(clock.instant()).thenReturn(start);
        var limiter = new RateLimitService(clock);
        limiter.check("login", 1, Duration.ofMinutes(15), "limited");
        org.mockito.Mockito.when(clock.instant()).thenReturn(start.plusSeconds(180));
        limiter.check("telegram", 60, Duration.ofMinutes(1), "limited");
        assertThatThrownBy(() -> limiter.check("login", 1, Duration.ofMinutes(15), "limited"))
                .isInstanceOf(ApiException.class);
        org.mockito.Mockito.when(clock.instant()).thenReturn(start.plusSeconds(900));
        org.assertj.core.api.Assertions.assertThatCode(() -> limiter.check("login", 1, Duration.ofMinutes(15), "limited"))
                .doesNotThrowAnyException();
    }

    @Test
    void changingIpCannotBypassAccountQuotaAndChangingEmailCannotBypassIpQuota() {
        org.springframework.test.util.ReflectionTestUtils.setField(rateLimitService, "loginMaxAttempts", 1);
        org.springframework.test.util.ReflectionTestUtils.setField(rateLimitService, "loginWindowMinutes", 15L);
        rateLimitService.checkLogin("ip-a", "one@test.local");
        assertThatThrownBy(() -> rateLimitService.checkLogin("ip-b", "ONE@test.local"))
                .isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> rateLimitService.checkLogin("ip-a", "two@test.local"))
                .isInstanceOf(ApiException.class);
    }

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
