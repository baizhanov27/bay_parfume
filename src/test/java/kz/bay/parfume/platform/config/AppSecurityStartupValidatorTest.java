package kz.bay.parfume.platform.config;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AppSecurityStartupValidatorTest {

    @Test
    void rejectsDemoSeedInProductionBeforeAnySeeding() {
        var validator = validator(true);
        ReflectionTestUtils.setField(validator, "seedTestData", true);
        assertThatThrownBy(() -> validator.run(null)).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("APP_SEED_TEST_DATA");
    }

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
    void run_allowsOmittingBootstrapCredentialsAfterFirstStart() {
        AppSecurityStartupValidator validator = validator(true);
        ReflectionTestUtils.setField(validator, "jwtSecret", "strong-secret-strong-secret-strong-secret-123");
        ReflectionTestUtils.setField(validator, "accessTtlMinutes", 60L);
        ReflectionTestUtils.setField(validator, "refreshTtlDays", 30L);
        ReflectionTestUtils.setField(validator, "initialAdminEmail", "");
        ReflectionTestUtils.setField(validator, "initialAdminPassword", "");

        assertThatCode(() -> validator.run(null)).doesNotThrowAnyException();
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {
            "replace_with_long_random_secret_at_least_64_characters",
            "replace-with-long-random-secret-for-dev-only"})
    void run_rejectsPublishedJwtPlaceholders(String secret) {
        var validator = validator(true);
        ReflectionTestUtils.setField(validator, "jwtSecret", secret);
        assertThatThrownBy(() -> validator.run(null)).isInstanceOf(IllegalStateException.class);
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {"initialAdminPassword", "initialTraderPassword"})
    void run_rejectsPublishedBootstrapPasswords(String field) {
        var validator = validator(true);
        ReflectionTestUtils.setField(validator, "jwtSecret", "strong-secret-strong-secret-strong-secret-123");
        ReflectionTestUtils.setField(validator, "accessTtlMinutes", 60L);
        ReflectionTestUtils.setField(validator, "refreshTtlDays", 30L);
        ReflectionTestUtils.setField(validator, field, "change_me_strong_admin_password");
        assertThatThrownBy(() -> validator.run(null)).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("placeholder");
    }

    @Test
    void securityValidatorsSortBeforeSeeders() {
        var app = validator(true);
        var telegram = new kz.bay.parfume.integration.telegram.config.TelegramSecurityStartupValidator(null, null);
        var seeder = new kz.bay.parfume.bootstrap.InitialAdminSeeder(null, null);
        java.util.List<Object> runners = new java.util.ArrayList<>(java.util.List.of(seeder, telegram, app));
        org.springframework.core.annotation.AnnotationAwareOrderComparator.sort(runners);
        org.assertj.core.api.Assertions.assertThat(runners).containsExactly(app, telegram, seeder);
    }

    private AppSecurityStartupValidator validator(boolean productionMode) {
        return new AppSecurityStartupValidator(new AppSecurityProperties(productionMode));
    }
}
