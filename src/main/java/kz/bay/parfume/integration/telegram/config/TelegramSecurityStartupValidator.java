package kz.bay.parfume.integration.telegram.config;

import kz.bay.parfume.platform.config.AppSecurityProperties;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@org.springframework.core.annotation.Order(org.springframework.core.Ordered.HIGHEST_PRECEDENCE + 1)
@Component
@RequiredArgsConstructor
public class TelegramSecurityStartupValidator implements ApplicationRunner {

    private final TelegramProperties telegramProperties;
    private final AppSecurityProperties appSecurityProperties;

    @Override
    public void run(ApplicationArguments args) {
        boolean requireRegistrationSecret = telegramProperties.registrationSecretRequired() || appSecurityProperties.productionMode();
        boolean requireWebhookSecret = telegramProperties.webhookSecretRequired() || appSecurityProperties.productionMode();

        if (requireRegistrationSecret && !telegramProperties.registrationSecretEnabled()) {
            throw new IllegalStateException("TELEGRAM_REGISTRATION_SECRET обязателен для production или если TELEGRAM_REGISTRATION_SECRET_REQUIRED=true");
        }
        if (requireWebhookSecret && !telegramProperties.webhookSecretEnabled()) {
            throw new IllegalStateException("TELEGRAM_WEBHOOK_SECRET обязателен для production или если TELEGRAM_WEBHOOK_SECRET_REQUIRED=true");
        }
    }
}
