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
@RequiredArgsConstructor
public class RateLimitService {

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
        String normalizedEmail = StringUtils.hasText(email) ? email.trim().toLowerCase() : "unknown";
        check("login:" + normalize(clientIp) + ":" + normalizedEmail, loginMaxAttempts, Duration.ofMinutes(loginWindowMinutes),
                "Слишком много попыток входа. Попробуйте позже.");
    }

    public void checkTelegram(String clientIp, String endpoint) {
        check("telegram:" + normalize(clientIp) + ":" + normalize(endpoint), telegramMaxAttempts, Duration.ofMinutes(telegramWindowMinutes),
                "Слишком много Telegram-запросов. Попробуйте позже.");
    }

    public void resetLogin(String clientIp, String email) {
        String normalizedEmail = StringUtils.hasText(email) ? email.trim().toLowerCase() : "unknown";
        attempts.remove("login:" + normalize(clientIp) + ":" + normalizedEmail);
    }

    synchronized void check(String key, int maxAttempts, Duration window, String message) {
        cleanupExpired(window.multipliedBy(2));
        OffsetDateTime now = OffsetDateTime.now();
        AttemptWindow current = attempts.get(key);
        if (current == null || current.windowStart.plus(window).isBefore(now)) {
            attempts.put(key, new AttemptWindow(now, 1));
            return;
        }
        int nextCount = current.count + 1;
        attempts.put(key, new AttemptWindow(current.windowStart, nextCount));
        if (nextCount > maxAttempts) {
            log.warn("Rate limit exceeded: key={}, attempts={}, maxAttempts={}, window={}", key, nextCount, maxAttempts, window);
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, message);
        }
    }

    private void cleanupExpired(Duration ttl) {
        OffsetDateTime threshold = OffsetDateTime.now().minus(ttl);
        attempts.entrySet().removeIf(entry -> entry.getValue().windowStart.isBefore(threshold));
    }

    private String normalize(String value) {
        return StringUtils.hasText(value) ? value.trim().toLowerCase() : "unknown";
    }

    private record AttemptWindow(OffsetDateTime windowStart, int count) {
    }
}
