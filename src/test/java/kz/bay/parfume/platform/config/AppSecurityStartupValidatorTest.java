package kz.bay.parfume.platform.config;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AppSecurityStartupValidatorTest {

    @Test
    void run_acceptsStrongNonProductionConfiguration() {
        AppSecurityStartupValidator validator = validator(false);
        ReflectionTestUtils.setField(validator, "jwtSecret", "strong-secret-strong-secret-strong-secret-123");
        ReflectionTestUtils.setField(validator, "accessTtlMinutes", 60L);
        ReflectionTestUtils.setField(validator, "refreshTtlDays", 30L);
        ReflectionTestUtils.setField(validator, "initialAdminEmail", "");
        ReflectionTestUtils.setField(validator, "initialAdminPassword", "");

        assertThatCode(() -> validator.run(null)).doesNotThrowAnyException();
    }

    @Test
    void run_rejectsShortJwtSecret() {
        AppSecurityStartupValidator validator = validator(false);
        ReflectionTestUtils.setField(validator, "jwtSecret", "short");
        ReflectionTestUtils.setField(validator, "accessTtlMinutes", 60L);
        ReflectionTestUtils.setField(validator, "refreshTtlDays", 30L);

        assertThatThrownBy(() -> validator.run(null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET");
    }

    @Test
    void run_rejectsDevPlaceholderJwtSecretInProduction() {
        AppSecurityStartupValidator validator = validator(true);
        ReflectionTestUtils.setField(validator, "jwtSecret", "replace-with-long-random-secret-for-dev-only");
        ReflectionTestUtils.setField(validator, "accessTtlMinutes", 60L);
        ReflectionTestUtils.setField(validator, "refreshTtlDays", 30L);
        ReflectionTestUtils.setField(validator, "initialAdminEmail", "admin@bay.kz");
        ReflectionTestUtils.setField(validator, "initialAdminPassword", "VeryStrongPassword123");

        assertThatThrownBy(() -> validator.run(null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("dev-placeholder");
    }

    @Test
    void run_rejectsTooLongAccessTokenTtl() {
        AppSecurityStartupValidator validator = validator(false);
        ReflectionTestUtils.setField(validator, "jwtSecret", "strong-secret-strong-secret-strong-secret-123");
        ReflectionTestUtils.setField(validator, "accessTtlMinutes", 120L);
        ReflectionTestUtils.setField(validator, "refreshTtlDays", 30L);

        assertThatThrownBy(() -> validator.run(null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_TTL_MINUTES");
    }

    @Test
    void run_requiresInitialAdminCredentialsInProduction() {
        AppSecurityStartupValidator validator = validator(true);
        ReflectionTestUtils.setField(validator, "jwtSecret", "strong-secret-strong-secret-strong-secret-123");
        ReflectionTestUtils.setField(validator, "accessTtlMinutes", 60L);
        ReflectionTestUtils.setField(validator, "refreshTtlDays", 30L);
        ReflectionTestUtils.setField(validator, "initialAdminEmail", "");
        ReflectionTestUtils.setField(validator, "initialAdminPassword", "");

        assertThatThrownBy(() -> validator.run(null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("INITIAL_ADMIN_EMAIL");
    }

    private AppSecurityStartupValidator validator(boolean productionMode) {
        return new AppSecurityStartupValidator(new AppSecurityProperties(productionMode));
    }
}
