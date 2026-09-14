package kz.bay.parfume.integration.telegram.config;

import kz.bay.parfume.platform.config.AppSecurityProperties;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TelegramSecurityStartupValidatorTest {

    @Test
    void run_acceptsEmptySecretsInNonProductionWhenNotRequired() {
        TelegramSecurityStartupValidator validator = new TelegramSecurityStartupValidator(
                new TelegramProperties("", "", "", false, "", false, false, 2000, 25),
                new AppSecurityProperties(false)
        );

        assertThatCode(() -> validator.run(null)).doesNotThrowAnyException();
    }

    @Test
    void run_requiresRegistrationSecretWhenFlagEnabled() {
        TelegramSecurityStartupValidator validator = new TelegramSecurityStartupValidator(
                new TelegramProperties("", "", "", true, "webhook-secret", false, false, 2000, 25),
                new AppSecurityProperties(false)
        );

        assertThatThrownBy(() -> validator.run(null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("TELEGRAM_REGISTRATION_SECRET");
    }

    @Test
    void run_requiresWebhookSecretInProduction() {
        TelegramSecurityStartupValidator validator = new TelegramSecurityStartupValidator(
                new TelegramProperties("", "", "registration-secret", false, "", false, false, 2000, 25),
                new AppSecurityProperties(true)
        );

        assertThatThrownBy(() -> validator.run(null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("TELEGRAM_WEBHOOK_SECRET");
    }

    @Test
    void run_acceptsBothSecretsInProduction() {
        TelegramSecurityStartupValidator validator = new TelegramSecurityStartupValidator(
                new TelegramProperties("", "", "registration-secret", false, "webhook-secret", false, false, 2000, 25),
                new AppSecurityProperties(true)
        );

        assertThatCode(() -> validator.run(null)).doesNotThrowAnyException();
    }
}
