package kz.bay.parfume.integration.telegram.application;

import kz.bay.parfume.modules.identity.dto.TelegramRegistrationRequest;
import kz.bay.parfume.integration.telegram.dto.TelegramUpdate;
import kz.bay.parfume.integration.telegram.domain.TelegramRegistrationSession;
import kz.bay.parfume.shared.security.Role;
import kz.bay.parfume.shared.exception.ApiException;
import kz.bay.parfume.integration.telegram.persistence.TelegramRegistrationSessionRepository;
import kz.bay.parfume.modules.identity.application.RegistrationService;
import kz.bay.parfume.integration.telegram.application.TelegramBotService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TelegramUpdateRouterTest {

    @Mock
    private RegistrationService registrationService;
    @Mock
    private TelegramBotService telegramBotService;
    @Mock
    private TelegramRegistrationSessionRepository sessionRepository;

    @InjectMocks
    private TelegramUpdateRouter router;

    @Test
    void handleStart_sendsRegistrationPrompt() {
        router.handle(update("12345", "777", "/start"));

        verify(telegramBotService).sendRegistrationPrompt("12345");
        verify(sessionRepository, never()).save(any());
    }

    @Test
    void registerCommand_createsCleanFullNameSession() {
        when(sessionRepository.findByChatId("12345")).thenReturn(Optional.empty());
        when(sessionRepository.save(any(TelegramRegistrationSession.class))).thenAnswer(invocation -> invocation.getArgument(0));

        router.handle(update("12345", "777", "/register"));

        ArgumentCaptor<TelegramRegistrationSession> sessionCaptor = ArgumentCaptor.forClass(TelegramRegistrationSession.class);
        verify(sessionRepository).save(sessionCaptor.capture());
        TelegramRegistrationSession session = sessionCaptor.getValue();
        assertThat(session.getChatId()).isEqualTo("12345");
        assertThat(session.getTelegramUserId()).isEqualTo("777");
        assertThat(session.getStep()).isEqualTo("FULL_NAME");
        assertThat(session.getFullName()).isNull();
        assertThat(session.getPhoneVerifiedAt()).isNull();
        verify(telegramBotService).notifyUser("12345", "Введите имя и фамилию.");
    }

    @Test
    void fullNameStep_requestsPhoneWithTelegramContactButton() {
        TelegramRegistrationSession session = session("FULL_NAME");
        when(sessionRepository.findByChatId("12345")).thenReturn(Optional.of(session));

        router.handle(update("12345", "777", "User Bay"));

        assertThat(session.getFullName()).isEqualTo("User Bay");
        assertThat(session.getStep()).isEqualTo("PHONE");
        verify(sessionRepository).save(session);
        verify(telegramBotService).sendPhoneRequest("12345");
    }

    @Test
    void phoneStep_rejectsManualPhoneBecauseOwnershipCannotBeVerified() {
        TelegramRegistrationSession session = session("PHONE");
        when(sessionRepository.findByChatId("12345")).thenReturn(Optional.of(session));

        router.handle(update("12345", "777", "+996700000000"));

        verify(telegramBotService).sendPhoneRequest("12345");
        verify(telegramBotService).notifyUser("12345", "Номер нельзя вводить вручную. Нажмите кнопку «Отправить номер телефона», чтобы Telegram передал ваш подтверждённый контакт.");
        verify(sessionRepository, never()).save(session);
    }

    @Test
    void phoneStep_rejectsContactFromAnotherTelegramUser() {
        TelegramRegistrationSession session = session("PHONE");
        when(sessionRepository.findByChatId("12345")).thenReturn(Optional.of(session));

        router.handle(contactUpdate("12345", "777", "+996700000000", 999L));

        verify(telegramBotService).notifyUser("12345", "Отправьте именно свой номер телефона через кнопку Telegram, а не контакт другого пользователя.");
        verify(sessionRepository, never()).save(session);
    }

    @Test
    void phoneStep_acceptsOwnTelegramContactAndMovesToEmail() {
        TelegramRegistrationSession session = session("PHONE");
        when(sessionRepository.findByChatId("12345")).thenReturn(Optional.of(session));

        router.handle(contactUpdate("12345", "777", "+996700000000", 777L));

        assertThat(session.getPhone()).isEqualTo("+996700000000");
        assertThat(session.getStep()).isEqualTo("EMAIL");
        assertThat(session.getPhoneVerificationCode()).isNull();
        assertThat(session.getPhoneVerificationExpiresAt()).isNull();
        assertThat(session.getPhoneVerificationAttempts()).isZero();
        assertThat(session.getPhoneVerifiedAt()).isNotNull();
        verify(sessionRepository).save(session);
        verify(telegramBotService).notifyUserAndRemoveKeyboard("12345", "Номер телефона подтверждён через Telegram. Введите email для входа в web-приложение.");
    }

    @Test
    void emailStep_showsRoleButtons() {
        TelegramRegistrationSession session = session("EMAIL");
        when(sessionRepository.findByChatId("12345")).thenReturn(Optional.of(session));

        router.handle(update("12345", "777", "user@bay.kz"));

        assertThat(session.getEmail()).isEqualTo("user@bay.kz");
        assertThat(session.getStep()).isEqualTo("ROLE");
        verify(sessionRepository).save(session);
        verify(telegramBotService).sendRoleButtons("12345");
    }

    @Test
    void registrationFlow_collectsFieldsCreatesRegistrationAndDeletesSession() {
        TelegramRegistrationSession session = verifiedRoleSession();
        when(sessionRepository.findByChatId("12345")).thenReturn(Optional.of(session));

        router.handle(update("12345", "777", "Продавец"));

        ArgumentCaptor<TelegramRegistrationRequest> requestCaptor = ArgumentCaptor.forClass(TelegramRegistrationRequest.class);
        verify(registrationService).createFromTelegram(requestCaptor.capture());
        TelegramRegistrationRequest request = requestCaptor.getValue();
        assertThat(request.fullName()).isEqualTo("User Bay");
        assertThat(request.phone()).isEqualTo("+996700000000");
        assertThat(request.email()).isEqualTo("user@bay.kz");
        assertThat(request.requestedRole()).isEqualTo(Role.TRADER);
        assertThat(request.telegramChatId()).isEqualTo("12345");
        assertThat(request.telegramUserId()).isEqualTo("777");
        verify(sessionRepository).delete(session);
        verify(telegramBotService).notifyUserAndRemoveKeyboard("12345", "Заявка отправлена ADMIN на проверку. После подтверждения придёт ссылка для создания пароля.");
    }

    @Test
    void registrationFlow_mapsAdminButtonToAdminRole() {
        TelegramRegistrationSession session = verifiedRoleSession();
        when(sessionRepository.findByChatId("12345")).thenReturn(Optional.of(session));

        router.handle(update("12345", "777", "Админ"));

        ArgumentCaptor<TelegramRegistrationRequest> requestCaptor = ArgumentCaptor.forClass(TelegramRegistrationRequest.class);
        verify(registrationService).createFromTelegram(requestCaptor.capture());
        assertThat(requestCaptor.getValue().requestedRole()).isEqualTo(Role.ADMIN);
    }

    @Test
    void registrationFlow_keepsSessionAndShowsBusinessErrorWhenCreateFails() {
        TelegramRegistrationSession session = verifiedRoleSession();
        when(sessionRepository.findByChatId("12345")).thenReturn(Optional.of(session));
        when(registrationService.createFromTelegram(any())).thenThrow(new ApiException(HttpStatus.CONFLICT, "Заявка уже ожидает проверки"));

        router.handle(update("12345", "777", "Админ"));

        verify(sessionRepository, never()).delete(session);
        verify(telegramBotService).notifyUser("12345", "Заявка уже ожидает проверки");
    }

    @Test
    void registrationFlow_rejectsInvalidRoleWithoutCallingRegistrationService() {
        TelegramRegistrationSession session = verifiedRoleSession();
        when(sessionRepository.findByChatId("12345")).thenReturn(Optional.of(session));

        router.handle(update("12345", "777", "OWNER"));

        verify(registrationService, never()).createFromTelegram(any());
        verify(telegramBotService).sendRoleButtons("12345");
        verify(telegramBotService).notifyUser("12345", "Выберите роль кнопкой: Админ или Продавец.");
    }

    private TelegramRegistrationSession verifiedRoleSession() {
        TelegramRegistrationSession session = session("ROLE");
        session.setFullName("User Bay");
        session.setPhone("+996700000000");
        session.setPhoneVerifiedAt(OffsetDateTime.now());
        session.setEmail("user@bay.kz");
        return session;
    }

    private TelegramRegistrationSession session(String step) {
        TelegramRegistrationSession session = new TelegramRegistrationSession();
        session.setChatId("12345");
        session.setTelegramUserId("777");
        session.setStep(step);
        return session;
    }

    private TelegramUpdate update(String chatId, String userId, String text) {
        return new TelegramUpdate(
                1L,
                new TelegramUpdate.Message(
                        new TelegramUpdate.Chat(Long.valueOf(chatId), "private", "bay_user"),
                        new TelegramUpdate.From(Long.valueOf(userId), "Bay", "User", "bay_user"),
                        text,
                        null
                )
        );
    }

    private TelegramUpdate contactUpdate(String chatId, String userId, String phone, Long contactUserId) {
        return new TelegramUpdate(
                1L,
                new TelegramUpdate.Message(
                        new TelegramUpdate.Chat(Long.valueOf(chatId), "private", "bay_user"),
                        new TelegramUpdate.From(Long.valueOf(userId), "Bay", "User", "bay_user"),
                        "",
                        new TelegramUpdate.Contact(phone, "Bay", "User", contactUserId)
                )
        );
    }
}
