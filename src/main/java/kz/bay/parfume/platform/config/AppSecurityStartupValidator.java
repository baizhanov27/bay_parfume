package kz.bay.parfume.platform.config;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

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

    @Override
    public void run(ApplicationArguments args) {
        if (!StringUtils.hasText(jwtSecret) || jwtSecret.length() < 32) {
            throw new IllegalStateException("JWT_SECRET должен быть задан и быть минимум 32 символа");
        }
        if (appSecurityProperties.productionMode() && DEV_JWT_SECRET.equals(jwtSecret)) {
            throw new IllegalStateException("JWT_SECRET в production не может быть dev-placeholder значением");
        }
        if (accessTtlMinutes == null || accessTtlMinutes < 5 || accessTtlMinutes > 60) {
            throw new IllegalStateException("JWT_TTL_MINUTES для production-ready режима должен быть от 5 до 60 минут");
        }
        if (refreshTtlDays == null || refreshTtlDays < 1 || refreshTtlDays > 60) {
            throw new IllegalStateException("JWT_REFRESH_TTL_DAYS должен быть от 1 до 60 дней");
        }
        if (appSecurityProperties.productionMode()
                && (!StringUtils.hasText(initialAdminEmail) || !StringUtils.hasText(initialAdminPassword))) {
            throw new IllegalStateException("INITIAL_ADMIN_EMAIL и INITIAL_ADMIN_PASSWORD обязательны для первого production-запуска");
        }
        if (StringUtils.hasText(initialAdminPassword) && initialAdminPassword.length() < 12) {
            throw new IllegalStateException("INITIAL_ADMIN_PASSWORD должен быть минимум 12 символов");
        }
        if (StringUtils.hasText(initialTraderPassword) && initialTraderPassword.length() < 12) {
            throw new IllegalStateException("INITIAL_TRADER_PASSWORD должен быть минимум 12 символов");
        }
    }
}
