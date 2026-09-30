package kz.bay.parfume.platform.config;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@org.springframework.core.annotation.Order(org.springframework.core.Ordered.HIGHEST_PRECEDENCE)
@Component
@RequiredArgsConstructor
public class AppSecurityStartupValidator implements ApplicationRunner {

    private static final String DEV_JWT_SECRET = "replace-with-long-random-secret-for-dev-only";

    private final AppSecurityProperties appSecurityProperties;

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    @Value("${app.jwt.ttl-minutes}")
    private Long accessTtlMinutes;

    @Value("${app.jwt.refresh-ttl-days:30}")
    private Long refreshTtlDays;

    @Value("${app.initial-admin.email:}")
    private String initialAdminEmail;

    @Value("${app.initial-admin.password:}")
    private String initialAdminPassword;

    @Value("${app.initial-trader.password:}")
    private String initialTraderPassword;

    @Value("${app.seed-test-data:false}")
    private boolean seedTestData;

    @Override
    public void run(ApplicationArguments args) {
        if (appSecurityProperties.productionMode() && seedTestData) {
            throw new IllegalStateException("APP_SEED_TEST_DATA запрещён в production");
        }
        if (!kz.bay.parfume.shared.security.PasswordPolicy.fitsBcrypt(initialAdminPassword)
                || !kz.bay.parfume.shared.security.PasswordPolicy.fitsBcrypt(initialTraderPassword)) {
            throw new IllegalStateException("Bootstrap password должен занимать не более 72 байт UTF-8");
        }
        if (!StringUtils.hasText(jwtSecret) || jwtSecret.length() < 32) {
            throw new IllegalStateException("JWT_SECRET должен быть задан и быть минимум 32 символа");
        }
        if (appSecurityProperties.productionMode() && (DEV_JWT_SECRET.equals(jwtSecret) || isPlaceholder(jwtSecret))) {
            throw new IllegalStateException("JWT_SECRET в production не может быть dev-placeholder значением");
        }
        if (accessTtlMinutes == null || accessTtlMinutes < 5 || accessTtlMinutes > 60) {
            throw new IllegalStateException("JWT_TTL_MINUTES для production-ready режима должен быть от 5 до 60 минут");
        }
        if (refreshTtlDays == null || refreshTtlDays < 1 || refreshTtlDays > 60) {
            throw new IllegalStateException("JWT_REFRESH_TTL_DAYS должен быть от 1 до 60 дней");
        }
        if (appSecurityProperties.productionMode()
                && (isPlaceholder(initialAdminPassword) || isPlaceholder(initialTraderPassword))) {
            throw new IllegalStateException("Bootstrap password не может быть placeholder значением");
        }
        if (StringUtils.hasText(initialAdminPassword) && initialAdminPassword.length() < 12) {
            throw new IllegalStateException("INITIAL_ADMIN_PASSWORD должен быть минимум 12 символов");
        }
        if (StringUtils.hasText(initialTraderPassword) && initialTraderPassword.length() < 12) {
            throw new IllegalStateException("INITIAL_TRADER_PASSWORD должен быть минимум 12 символов");
        }
    }

    private boolean isPlaceholder(String value) {
        if (value == null) return false;
        String normalized = value.trim().toLowerCase(java.util.Locale.ROOT).replace('-', '_');
        return normalized.startsWith("replace_") || normalized.startsWith("change_me")
                || normalized.startsWith("changeme") || normalized.contains("placeholder");
    }
}
