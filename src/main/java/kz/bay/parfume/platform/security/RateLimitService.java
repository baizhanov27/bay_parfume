package kz.bay.parfume.platform.security;

import kz.bay.parfume.shared.exception.ApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
public class RateLimitService {

    private final java.time.Clock clock;

    public RateLimitService() {
        this(java.time.Clock.systemUTC());
    }

    RateLimitService(java.time.Clock clock) {
        this.clock = clock;
    }

    private final Map<String, AttemptWindow> attempts = new ConcurrentHashMap<>();

    @Value("${app.rate-limit.login.max-attempts:10}")
    private int loginMaxAttempts;

    @Value("${app.rate-limit.login.window-minutes:15}")
    private long loginWindowMinutes;

    @Value("${app.rate-limit.telegram.max-attempts:60}")
    private int telegramMaxAttempts;

    @Value("${app.rate-limit.telegram.window-minutes:1}")
    private long telegramWindowMinutes;

    public void checkLogin(String clientIp, String email) {
        String normalizedEmail = StringUtils.hasText(email) ? email.trim().toLowerCase(java.util.Locale.ROOT) : "unknown";
        check("login-ip:" + normalize(clientIp), loginMaxAttempts, Duration.ofMinutes(loginWindowMinutes),
                "Слишком много попыток входа. Попробуйте позже.");
        check("login-account:" + normalizedEmail, loginMaxAttempts, Duration.ofMinutes(loginWindowMinutes),
                "Слишком много попыток входа. Попробуйте позже.");
    }

    public void checkTelegram(String clientIp, String endpoint) {
        check("telegram:" + normalize(clientIp) + ":" + normalize(endpoint), telegramMaxAttempts, Duration.ofMinutes(telegramWindowMinutes),
                "Слишком много Telegram-запросов. Попробуйте позже.");
    }

    public void resetLogin(String clientIp, String email) {
        String normalizedEmail = StringUtils.hasText(email) ? email.trim().toLowerCase(java.util.Locale.ROOT) : "unknown";
        attempts.remove("login-account:" + normalizedEmail);
    }

    synchronized void check(String key, int maxAttempts, Duration window, String message) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        cleanupExpired(now);
        AttemptWindow current = attempts.get(key);
        if (current == null || !current.expiresAt.isAfter(now)) {
            attempts.put(key, new AttemptWindow(now.plus(window), 1));
            return;
        }
        int nextCount = current.count < Integer.MAX_VALUE ? current.count + 1 : current.count;
        attempts.put(key, new AttemptWindow(current.expiresAt, nextCount));
        if (nextCount > maxAttempts) {
            log.warn("Rate limit exceeded: key={}, attempts={}, maxAttempts={}, window={}", key, nextCount, maxAttempts, window);
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, message);
        }
    }

    private void cleanupExpired(OffsetDateTime now) {
        attempts.entrySet().removeIf(entry -> !entry.getValue().expiresAt.isAfter(now));
    }

    private String normalize(String value) {
        return StringUtils.hasText(value) ? value.trim().toLowerCase() : "unknown";
    }

    private record AttemptWindow(OffsetDateTime expiresAt, int count) {
    }
}
