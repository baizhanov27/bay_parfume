package kz.bay.parfume.integration.telegram.application;

import jakarta.annotation.PostConstruct;
import kz.bay.parfume.integration.telegram.config.TelegramProperties;
import kz.bay.parfume.integration.telegram.dto.TelegramGetUpdatesResponse;
import kz.bay.parfume.integration.telegram.dto.TelegramUpdate;
import kz.bay.parfume.integration.telegram.application.TelegramUpdateRouter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.telegram", name = "long-polling-enabled", havingValue = "true")
public class TelegramLongPollingService {

    private final TelegramProperties properties;
    private final TelegramInbox telegramInbox;
    private final RestClient.Builder restClientBuilder;
    private final AtomicBoolean polling = new AtomicBoolean(false);

    private volatile Long nextOffset;

    @PostConstruct
    void initializeLongPolling() {
        if (!StringUtils.hasText(properties.botToken())) {
            log.warn("Telegram long polling is enabled, but TELEGRAM_BOT_TOKEN is empty");
            return;
        }
        deleteWebhookIfPresent();
        log.info("Telegram long polling enabled. Incoming /start and /register messages will be read via getUpdates.");
    }

    @Scheduled(fixedDelayString = "${app.telegram.long-polling-interval-ms:2000}")
    public void pollUpdates() {
        if (!StringUtils.hasText(properties.botToken())) {
            return;
        }
        if (!polling.compareAndSet(false, true)) {
            return;
        }

        try {
            nextOffset = telegramInbox.nextOffset();
            var factory = new org.springframework.http.client.SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(3000); factory.setReadTimeout((Math.min(50, Math.max(1, properties.longPollingTimeoutSeconds())) + 5) * 1000);
            TelegramGetUpdatesResponse response = restClientBuilder.clone().requestFactory(factory).build()
                    .get()
                    .uri(getUpdatesUrl())
                    .retrieve()
                    .body(TelegramGetUpdatesResponse.class);

            if (response == null || !response.ok()) {
                log.warn("Telegram getUpdates returned unsuccessful response");
                return;
            }

            List<TelegramUpdate> updates = response.result() == null ? List.of() : response.result();
            for (TelegramUpdate update : updates.stream().filter(java.util.Objects::nonNull)
                    .sorted(Comparator.comparing(TelegramUpdate::updateId, Comparator.nullsLast(Long::compareTo))).toList()) {
                telegramInbox.accept(update, true);
            }
        } catch (HttpClientErrorException.Conflict ex) {
            log.warn("Telegram long polling conflict: check webhook and number of polling instances");
        } catch (RuntimeException ex) {
            log.warn("Telegram long polling failed errorType={}", ex.getClass().getSimpleName());
        } finally {
            polling.set(false);
        }
    }

    private void deleteWebhookIfPresent() {
        try {
            var factory = new org.springframework.http.client.SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(3000); factory.setReadTimeout(5000);
            restClientBuilder.clone().requestFactory(factory).build()
                    .get()
                    .uri("https://api.telegram.org/bot{token}/deleteWebhook?drop_pending_updates=false", properties.botToken())
                    .retrieve()
                    .toBodilessEntity();
        } catch (RuntimeException ex) {
            log.warn("Telegram deleteWebhook failed errorType={}", ex.getClass().getSimpleName());
        }
    }

    private String getUpdatesUrl() {
        StringBuilder url = new StringBuilder("https://api.telegram.org/bot")
                .append(properties.botToken())
                .append("/getUpdates?timeout=")
                .append(Math.min(50, Math.max(1, properties.longPollingTimeoutSeconds())));
        if (nextOffset != null) {
            url.append("&offset=").append(nextOffset);
        }
        return url.toString();
    }
}
