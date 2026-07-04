package kz.bay.parfume.service;

import kz.bay.parfume.config.TelegramProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

@Slf4j
@Service
@RequiredArgsConstructor
public class TelegramBotService {

    private final TelegramProperties properties;
    private final RestClient.Builder restClientBuilder;

    public void notifyAdmins(String message) {
        if (!StringUtils.hasText(properties.adminChatIds())) {
            log.info("Telegram admin notification skipped, admin chat ids are empty: {}", message);
            return;
        }
        for (String chatId : properties.adminChatIds().split(",")) {
            notifyUser(chatId.trim(), message);
        }
    }

    public void notifyUser(String chatId, String message) {
        if (!StringUtils.hasText(chatId)) {
            log.info("Telegram notification skipped, chatId is empty: {}", message);
            return;
        }
        if (!StringUtils.hasText(properties.botToken())) {
            log.info("Telegram notification to {}: {}", chatId, message);
            return;
        }

        try {
            restClientBuilder.build()
                    .post()
                    .uri("https://api.telegram.org/bot{token}/sendMessage", properties.botToken())
                    .body(new SendMessageRequest(chatId, message))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RuntimeException ex) {
            log.warn("Telegram notification failed for chatId={}: {}", chatId, ex.getMessage());
        }
    }

    private record SendMessageRequest(String chat_id, String text) {
    }
}
