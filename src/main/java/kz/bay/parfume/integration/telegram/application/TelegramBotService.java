package kz.bay.parfume.integration.telegram.application;

import kz.bay.parfume.integration.telegram.config.TelegramProperties;
import kz.bay.parfume.modules.identity.domain.User;
import kz.bay.parfume.modules.identity.domain.UserStatus;
import kz.bay.parfume.modules.identity.persistence.UserRepository;
import kz.bay.parfume.shared.security.Role;
import java.util.LinkedHashSet;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class TelegramBotService implements kz.bay.parfume.shared.notification.NotificationGateway {

    private final TelegramProperties properties;
    private final RestClient.Builder restClientBuilder;
    private final UserRepository userRepository;

    public void notifyAdmins(String message) {
        var recipients = new LinkedHashSet<String>();
        for (User admin : userRepository.findAllByRoleAndStatus(Role.ADMIN, UserStatus.ACTIVE)) {
            if (StringUtils.hasText(admin.getTelegramChatId())) {
                recipients.add(admin.getTelegramChatId().trim());
            }
        }
        // Preserve legacy recipients (including the initial admin without a linked chat).
        // Once a chat belongs to an application user, their current role/status takes precedence.
        if (StringUtils.hasText(properties.adminChatIds())) {
            for (String configuredChatId : properties.adminChatIds().split(",")) {
                String chatId = configuredChatId.trim();
                if (!StringUtils.hasText(chatId) || recipients.contains(chatId)) continue;
                List<User> linkedUsers = userRepository.findAllByTelegramChatId(chatId);
                if (linkedUsers.isEmpty() || linkedUsers.stream().anyMatch(user ->
                        user.getRole() == Role.ADMIN && user.getStatus() == UserStatus.ACTIVE)) {
                    recipients.add(chatId);
                }
            }
        }
        if (recipients.isEmpty()) {
            log.info("Telegram notification skipped: missing admin recipients");
        }
        recipients.forEach(chatId -> notifyUser(chatId, message));
    }

    public void sendRegistrationPrompt(String chatId) {
        sendMessage(chatId,
                "BAY Parfume Bot. Нажмите «Регистрация» или отправьте /register. Для отмены используйте /cancel.",
                Map.<String, Object>of(
                        "keyboard", List.of(List.of(Map.of("text", "Регистрация"))),
                        "resize_keyboard", true,
                        "one_time_keyboard", true
                ));
    }

    public void sendPhoneRequest(String chatId) {
        sendMessage(chatId,
                "Подтвердите номер телефона через Telegram. Нажмите кнопку ниже «Отправить номер телефона». Ввод вручную не принимается, потому что так нельзя подтвердить владельца номера.",
                Map.<String, Object>of(
                        "keyboard", List.of(List.of(Map.of(
                                "text", "Отправить номер телефона",
                                "request_contact", true
                        ))),
                        "resize_keyboard", true,
                        "one_time_keyboard", true
                ));
    }

    public void sendRoleButtons(String chatId) {
        sendMessage(chatId,
                "Выберите желаемую роль.",
                Map.<String, Object>of(
                        "keyboard", List.of(
                                List.of(Map.of("text", "Продавец")),
                                List.of(Map.of("text", "Админ"))
                        ),
                        "resize_keyboard", true,
                        "one_time_keyboard", true
                ));
    }

    public void notifyUser(String chatId, String message) {
        sendMessage(chatId, message, null);
    }

    public void notifyUserAndRemoveKeyboard(String chatId, String message) {
        sendMessage(chatId, message, Map.of("remove_keyboard", true));
    }

    private void sendMessage(String chatId, String message, Map<String, Object> replyMarkup) {
        if (!StringUtils.hasText(chatId)) {
            log.info("Telegram notification skipped, chatId is empty: {}", message);
            return;
        }
        if (!StringUtils.hasText(properties.botToken())) {
            log.info("Telegram notification to {}: {}", chatId, message);
            return;
        }

        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("chat_id", chatId);
            body.put("text", message);
            if (replyMarkup != null) {
                body.put("reply_markup", replyMarkup);
            }

            restClientBuilder.build()
                    .post()
                    .uri("https://api.telegram.org/bot{token}/sendMessage", properties.botToken())
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RuntimeException ex) {
            log.warn("Telegram notification failed for chatId={}: {}", chatId, ex.getMessage());
        }
    }
}
