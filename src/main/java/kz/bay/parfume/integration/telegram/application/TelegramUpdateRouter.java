package kz.bay.parfume.integration.telegram.application;

import kz.bay.parfume.modules.identity.dto.TelegramRegistrationRequest;
import kz.bay.parfume.integration.telegram.dto.TelegramUpdate;
import kz.bay.parfume.integration.telegram.domain.TelegramRegistrationSession;
import kz.bay.parfume.shared.security.Role;
import kz.bay.parfume.shared.exception.ApiException;
import kz.bay.parfume.integration.telegram.persistence.TelegramRegistrationSessionRepository;
import kz.bay.parfume.modules.identity.application.RegistrationService;
import kz.bay.parfume.integration.telegram.application.TelegramBotService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class TelegramUpdateRouter {

    private static final String STEP_FULL_NAME = "FULL_NAME";
    private static final String STEP_PHONE = "PHONE";
    private static final String STEP_PHONE_VERIFICATION = "PHONE_VERIFICATION";
    private static final String STEP_EMAIL = "EMAIL";
    private static final String STEP_ROLE = "ROLE";
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[+0-9 ()-]{7,32}$");
    private static final int PHONE_CODE_TTL_MINUTES = 10;
    private static final int PHONE_CODE_MAX_ATTEMPTS = 5;

    private final RegistrationService registrationService;
    private final TelegramBotService telegramBotService;
    private final TelegramRegistrationSessionRepository sessionRepository;
    private final SecureRandom secureRandom = new SecureRandom();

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
        TelegramUpdate.Contact contact = update.message().contact();
        if (text.isBlank() && contact == null) {
            telegramBotService.notifyUser(chatId, "Отправьте текстовое сообщение или номер телефона.");
            return;
        }

        if ("/start".equalsIgnoreCase(text)) {
            telegramBotService.sendRegistrationPrompt(chatId);
            return;
        }
        if ("/register".equalsIgnoreCase(text) || "регистрация".equalsIgnoreCase(text)) {
            startRegistration(chatId, telegramUserId);
            return;
        }
        if ("/cancel".equalsIgnoreCase(text)) {
            sessionRepository.findByChatId(chatId).ifPresent(sessionRepository::delete);
            telegramBotService.notifyUserAndRemoveKeyboard(chatId, "Регистрация отменена.");
            return;
        }

        TelegramRegistrationSession session = sessionRepository.findByChatId(chatId).orElse(null);
        if (session == null) {
            telegramBotService.notifyUser(chatId, "Чтобы начать регистрацию, отправьте /register.");
            return;
        }

        continueRegistration(session, text, contact, telegramUserId);
    }

    private void startRegistration(String chatId, String telegramUserId) {
        TelegramRegistrationSession session = sessionRepository.findByChatId(chatId).orElseGet(TelegramRegistrationSession::new);
        session.setChatId(chatId);
        session.setTelegramUserId(telegramUserId);
        session.setStep(STEP_FULL_NAME);
        session.setFullName(null);
        session.setPhone(null);
        session.setPhoneVerificationCode(null);
        session.setPhoneVerificationExpiresAt(null);
        session.setPhoneVerificationAttempts(0);
        session.setPhoneVerifiedAt(null);
        session.setEmail(null);
        session.setRequestedRole(null);
        sessionRepository.save(session);
        telegramBotService.notifyUser(chatId, "Введите имя и фамилию.");
    }

    private void continueRegistration(TelegramRegistrationSession session, String text, TelegramUpdate.Contact contact, String telegramUserId) {
        switch (session.getStep()) {
            case STEP_FULL_NAME -> handleFullName(session, text);
            case STEP_PHONE -> handlePhone(session, text, contact, telegramUserId);
            case STEP_PHONE_VERIFICATION -> handlePhoneVerification(session, text);
            case STEP_EMAIL -> handleEmail(session, text);
            case STEP_ROLE -> finishRegistration(session, text);
            default -> startRegistration(session.getChatId(), session.getTelegramUserId());
        }
    }

    private void handleFullName(TelegramRegistrationSession session, String text) {
        if (!kz.bay.parfume.shared.validation.RegistrationFields.validName(text)) {
            telegramBotService.notifyUser(session.getChatId(), "Имя должно содержать от 3 до 120 символов. Введите имя и фамилию.");
            return;
        }
        session.setFullName(text);
        session.setStep(STEP_PHONE);
        sessionRepository.save(session);
        telegramBotService.sendPhoneRequest(session.getChatId());
    }

    private void handlePhone(TelegramRegistrationSession session, String text, TelegramUpdate.Contact contact, String telegramUserId) {
        if (contact == null) {
            telegramBotService.sendPhoneRequest(session.getChatId());
            telegramBotService.notifyUser(
                    session.getChatId(),
                    "Номер нельзя вводить вручную. Нажмите кнопку «Отправить номер телефона», чтобы Telegram передал ваш подтверждённый контакт."
            );
            return;
        }

        if (contact.userId() == null || telegramUserId == null || !String.valueOf(contact.userId()).equals(telegramUserId)) {
            telegramBotService.notifyUser(session.getChatId(), "Отправьте именно свой номер телефона через кнопку Telegram, а не контакт другого пользователя.");
            return;
        }

        String phone = extractPhone(text, contact);
        if (!PHONE_PATTERN.matcher(phone).matches()) {
            telegramBotService.sendPhoneRequest(session.getChatId());
            telegramBotService.notifyUser(session.getChatId(), "Telegram передал некорректный номер телефона. Попробуйте отправить контакт ещё раз.");
            return;
        }

        session.setPhone(phone);
        session.setPhoneVerificationCode(null);
        session.setPhoneVerificationExpiresAt(null);
        session.setPhoneVerificationAttempts(0);
        session.setPhoneVerifiedAt(OffsetDateTime.now());
        session.setStep(STEP_EMAIL);
        sessionRepository.save(session);

        telegramBotService.notifyUserAndRemoveKeyboard(
                session.getChatId(),
                "Номер телефона подтверждён через Telegram. Введите email для входа в web-приложение."
        );
    }


    private void handlePhoneVerification(TelegramRegistrationSession session, String text) {
        if (session.getPhoneVerificationExpiresAt() == null || OffsetDateTime.now().isAfter(session.getPhoneVerificationExpiresAt())) {
            session.setStep(STEP_PHONE);
            session.setPhoneVerificationCode(null);
            session.setPhoneVerificationExpiresAt(null);
            session.setPhoneVerificationAttempts(0);
            sessionRepository.save(session);
            telegramBotService.sendPhoneRequest(session.getChatId());
            telegramBotService.notifyUser(session.getChatId(), "Код подтверждения истёк. Отправьте номер телефона ещё раз.");
            return;
        }

        if (!text.matches("^\\d{6}$")) {
            telegramBotService.notifyUser(session.getChatId(), "Введите 6-значный код подтверждения.");
            return;
        }

        if (!text.equals(session.getPhoneVerificationCode())) {
            session.setPhoneVerificationAttempts(session.getPhoneVerificationAttempts() + 1);
            if (session.getPhoneVerificationAttempts() >= PHONE_CODE_MAX_ATTEMPTS) {
                session.setStep(STEP_PHONE);
                session.setPhoneVerificationCode(null);
                session.setPhoneVerificationExpiresAt(null);
                session.setPhoneVerificationAttempts(0);
                sessionRepository.save(session);
                telegramBotService.sendPhoneRequest(session.getChatId());
                telegramBotService.notifyUser(session.getChatId(), "Слишком много неверных попыток. Отправьте номер телефона ещё раз.");
                return;
            }
            sessionRepository.save(session);
            telegramBotService.notifyUser(session.getChatId(), "Неверный код. Попробуйте ещё раз.");
            return;
        }

        session.setPhoneVerifiedAt(OffsetDateTime.now());
        session.setPhoneVerificationCode(null);
        session.setPhoneVerificationExpiresAt(null);
        session.setPhoneVerificationAttempts(0);
        session.setStep(STEP_EMAIL);
        sessionRepository.save(session);
        telegramBotService.notifyUser(session.getChatId(), "Номер подтверждён. Введите email для входа в web-приложение.");
    }

    private void handleEmail(TelegramRegistrationSession session, String text) {
        if (!kz.bay.parfume.shared.validation.RegistrationFields.validEmail(text)) {
            telegramBotService.notifyUser(session.getChatId(), "Email выглядит некорректно. Введите email ещё раз.");
            return;
        }
        session.setEmail(text.toLowerCase(Locale.ROOT));
        session.setStep(STEP_ROLE);
        sessionRepository.save(session);
        telegramBotService.sendRoleButtons(session.getChatId());
    }

    private void finishRegistration(TelegramRegistrationSession session, String text) {
        Role role = parseRole(text);
        if (role == null) {
            telegramBotService.sendRoleButtons(session.getChatId());
            telegramBotService.notifyUser(session.getChatId(), "Выберите роль кнопкой: Админ или Продавец.");
            return;
        }
        if (session.getPhone() == null || session.getPhone().isBlank() || session.getPhoneVerifiedAt() == null) {
            session.setStep(STEP_PHONE);
            sessionRepository.save(session);
            telegramBotService.sendPhoneRequest(session.getChatId());
            telegramBotService.notifyUser(session.getChatId(), "Перед созданием заявки нужно подтвердить номер телефона.");
            return;
        }

        if (!kz.bay.parfume.shared.validation.RegistrationFields.validName(session.getFullName())) {
            session.setStep(STEP_FULL_NAME); sessionRepository.save(session);
            telegramBotService.notifyUser(session.getChatId(), "Введите ФИО от 3 до 120 символов."); return;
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
            telegramBotService.notifyUserAndRemoveKeyboard(session.getChatId(), "Заявка отправлена ADMIN на проверку. После подтверждения придёт ссылка для создания пароля.");
        } catch (ApiException ex) {
            session.setStep(STEP_EMAIL);
            sessionRepository.save(session);
            telegramBotService.notifyUser(session.getChatId(), ex.getMessage());
        }
    }

    private String extractPhone(String text, TelegramUpdate.Contact contact) {
        if (contact != null && contact.phoneNumber() != null) {
            return normalize(contact.phoneNumber());
        }
        return normalize(text);
    }

    private Role parseRole(String text) {
        String normalized = normalize(text).toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "админ", "admin" -> Role.ADMIN;
            case "продавец", "trader" -> Role.TRADER;
            default -> null;
        };
    }

    private String generateVerificationCode() {
        return String.format(Locale.ROOT, "%06d", secureRandom.nextInt(1_000_000));
    }

    private String normalize(String text) {
        return text == null ? "" : text.trim();
    }
}
