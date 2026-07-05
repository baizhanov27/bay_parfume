package kz.bay.parfume.telegram;

import kz.bay.parfume.dto.registration.TelegramRegistrationRequest;
import kz.bay.parfume.dto.telegram.TelegramUpdate;
import kz.bay.parfume.entity.telegram.TelegramRegistrationSession;
import kz.bay.parfume.enums.Role;
import kz.bay.parfume.exception.ApiException;
import kz.bay.parfume.repository.TelegramRegistrationSessionRepository;
import kz.bay.parfume.service.RegistrationService;
import kz.bay.parfume.service.TelegramBotService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class TelegramUpdateRouter {

    private static final String STEP_FULL_NAME = "FULL_NAME";
    private static final String STEP_PHONE = "PHONE";
    private static final String STEP_EMAIL = "EMAIL";
    private static final String STEP_ROLE = "ROLE";
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[+0-9 ()-]{7,32}$");

    private final RegistrationService registrationService;
    private final TelegramBotService telegramBotService;
    private final TelegramRegistrationSessionRepository sessionRepository;

    @Transactional
    public void handle(TelegramUpdate update) {
        if (update == null || update.message() == null || update.message().chat() == null) {
            return;
        }
        String chatId = String.valueOf(update.message().chat().id());
        String telegramUserId = update.message().from() == null || update.message().from().id() == null
                ? null
                : String.valueOf(update.message().from().id());
        String text = normalize(update.message().text());
        if (text.isBlank()) {
            telegramBotService.notifyUser(chatId, "Отправьте текстовое сообщение. Telegram снова изобрёл неоднозначность, но мы держимся.");
            return;
        }

        if ("/start".equalsIgnoreCase(text)) {
            telegramBotService.notifyUser(chatId, "BAY Parfume Bot. Для регистрации отправьте /register. Для отмены — /cancel.");
            return;
        }
        if ("/register".equalsIgnoreCase(text)) {
            startRegistration(chatId, telegramUserId);
            return;
        }
        if ("/cancel".equalsIgnoreCase(text)) {
            sessionRepository.findByChatId(chatId).ifPresent(sessionRepository::delete);
            telegramBotService.notifyUser(chatId, "Регистрация отменена.");
            return;
        }

        TelegramRegistrationSession session = sessionRepository.findByChatId(chatId).orElse(null);
        if (session == null) {
            telegramBotService.notifyUser(chatId, "Чтобы начать регистрацию, отправьте /register.");
            return;
        }

        continueRegistration(session, text);
    }

    private void startRegistration(String chatId, String telegramUserId) {
        TelegramRegistrationSession session = sessionRepository.findByChatId(chatId).orElseGet(TelegramRegistrationSession::new);
        session.setChatId(chatId);
        session.setTelegramUserId(telegramUserId);
        session.setStep(STEP_FULL_NAME);
        session.setFullName(null);
        session.setPhone(null);
        session.setEmail(null);
        session.setRequestedRole(null);
        sessionRepository.save(session);
        telegramBotService.notifyUser(chatId, "Введите имя и фамилию.");
    }

    private void continueRegistration(TelegramRegistrationSession session, String text) {
        switch (session.getStep()) {
            case STEP_FULL_NAME -> handleFullName(session, text);
            case STEP_PHONE -> handlePhone(session, text);
            case STEP_EMAIL -> handleEmail(session, text);
            case STEP_ROLE -> finishRegistration(session, text);
            default -> startRegistration(session.getChatId(), session.getTelegramUserId());
        }
    }

    private void handleFullName(TelegramRegistrationSession session, String text) {
        if (text.length() < 3) {
            telegramBotService.notifyUser(session.getChatId(), "Имя слишком короткое. Введите имя и фамилию.");
            return;
        }
        session.setFullName(text);
        session.setStep(STEP_PHONE);
        sessionRepository.save(session);
        telegramBotService.notifyUser(session.getChatId(), "Введите номер телефона.");
    }

    private void handlePhone(TelegramRegistrationSession session, String text) {
        if (!PHONE_PATTERN.matcher(text).matches()) {
            telegramBotService.notifyUser(session.getChatId(), "Номер телефона выглядит некорректно. Введите номер ещё раз.");
            return;
        }
        session.setPhone(text);
        session.setStep(STEP_EMAIL);
        sessionRepository.save(session);
        telegramBotService.notifyUser(session.getChatId(), "Введите email для входа в web-приложение.");
    }

    private void handleEmail(TelegramRegistrationSession session, String text) {
        if (!text.contains("@") || text.length() < 5) {
            telegramBotService.notifyUser(session.getChatId(), "Email выглядит некорректно. Введите email ещё раз.");
            return;
        }
        session.setEmail(text.toLowerCase(Locale.ROOT));
        session.setStep(STEP_ROLE);
        sessionRepository.save(session);
        telegramBotService.notifyUser(session.getChatId(), "Выберите роль: ADMIN или TRADER.");
    }

    private void finishRegistration(TelegramRegistrationSession session, String text) {
        Role role;
        try {
            role = Role.valueOf(text.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            telegramBotService.notifyUser(session.getChatId(), "Роль должна быть ADMIN или TRADER. Да, строго так, без творческого самовыражения.");
            return;
        }

        if (role != Role.ADMIN && role != Role.TRADER) {
            telegramBotService.notifyUser(session.getChatId(), "Роль должна быть ADMIN или TRADER.");
            return;
        }

        session.setRequestedRole(role);
        sessionRepository.save(session);

        try {
            registrationService.createFromTelegram(new TelegramRegistrationRequest(
                    session.getFullName(),
                    session.getPhone(),
                    session.getEmail(),
                    role,
                    session.getChatId(),
                    session.getTelegramUserId()
            ));
            sessionRepository.delete(session);
            telegramBotService.notifyUser(session.getChatId(), "Заявка отправлена ADMIN на проверку. После подтверждения придёт ссылка для создания пароля.");
        } catch (ApiException ex) {
            telegramBotService.notifyUser(session.getChatId(), ex.getMessage());
        }
    }

    private String normalize(String text) {
        return text == null ? "" : text.trim();
    }
}
