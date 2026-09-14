package kz.bay.parfume.integration.telegram.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.telegram")
public record TelegramProperties(
        String botToken,
        String adminChatIds,
        String registrationSecret,
        boolean registrationSecretRequired,
        String webhookSecret,
        boolean webhookSecretRequired,
        boolean longPollingEnabled,
        long longPollingIntervalMs,
        int longPollingTimeoutSeconds
) {
    public boolean registrationSecretEnabled() {
        return registrationSecret != null && !registrationSecret.isBlank();
    }

    public boolean webhookSecretEnabled() {
        return webhookSecret != null && !webhookSecret.isBlank();
    }
}
