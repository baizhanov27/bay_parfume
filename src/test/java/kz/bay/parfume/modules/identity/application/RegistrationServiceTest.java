package kz.bay.parfume.modules.identity.application;

import kz.bay.parfume.modules.audit.application.AuditLogService;
import kz.bay.parfume.shared.notification.NotificationGateway;

import kz.bay.parfume.modules.identity.dto.RegistrationDecisionRequest;
import kz.bay.parfume.modules.identity.dto.RegistrationRequestResponse;
import kz.bay.parfume.modules.identity.dto.TelegramRegistrationRequest;
import kz.bay.parfume.modules.identity.domain.PasswordSetupToken;
import kz.bay.parfume.modules.identity.domain.RegistrationRequest;
import kz.bay.parfume.modules.identity.domain.User;
import kz.bay.parfume.modules.identity.domain.RegistrationStatus;
import kz.bay.parfume.shared.security.Role;
import kz.bay.parfume.modules.identity.domain.UserStatus;
import kz.bay.parfume.shared.exception.ApiException;
import kz.bay.parfume.modules.identity.persistence.PasswordSetupTokenRepository;
import kz.bay.parfume.modules.identity.persistence.RegistrationRequestRepository;
import kz.bay.parfume.modules.identity.persistence.UserRepository;
import kz.bay.parfume.shared.security.SecurityUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RegistrationServiceTest {

    @Mock
    private RegistrationRequestRepository registrationRequestRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordSetupTokenRepository passwordSetupTokenRepository;
    @Mock
    private AuthService authService;
    @Mock
    private NotificationGateway notifications;
    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private RegistrationService registrationService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(registrationService, "frontendOrigin", "https://bay.example.com");
    }

    @Test
    void createFromTelegram_createsPendingRequestNormalizesEmailAndNotifies() {
        when(userRepository.existsByEmailIgnoreCase("user@bay.kz")).thenReturn(false);
        when(registrationRequestRepository.existsByEmailIgnoreCaseAndStatus("user@bay.kz", RegistrationStatus.PENDING)).thenReturn(false);
        when(registrationRequestRepository.save(any(RegistrationRequest.class))).thenAnswer(invocation -> {
            RegistrationRequest registration = invocation.getArgument(0);
            registration.setId(100L);
            return registration;
        });

        RegistrationRequestResponse response = registrationService.createFromTelegram(new TelegramRegistrationRequest(
                "  User Bay  ",
                " +996700000000 ",
                " USER@BAY.KZ ",
                Role.TRADER,
                "12345",
                "999"
        ));

        assertThat(response.id()).isEqualTo(100L);
        assertThat(response.fullName()).isEqualTo("User Bay");
        assertThat(response.email()).isEqualTo("user@bay.kz");
        assertThat(response.status()).isEqualTo(RegistrationStatus.PENDING);
        verify(notifications).notifyAdmins("Новая заявка на регистрацию: User Bay (TRADER)");
        verify(notifications).notifyUser("12345", "Заявка отправлена на проверку ADMIN.");
        verify(auditLogService).log(null, "REGISTRATION_REQUEST_CREATED", "REGISTRATION_REQUEST", 100L, "user@bay.kz");
    }

    @Test
    void createFromTelegram_rejectsDuplicateExistingUserEmail() {
        when(userRepository.existsByEmailIgnoreCase("user@bay.kz")).thenReturn(true);

        assertThatThrownBy(() -> registrationService.createFromTelegram(new TelegramRegistrationRequest(
                "User Bay",
                "+996700000000",
                "user@bay.kz",
                Role.ADMIN,
                "12345",
                null
        )))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Пользователь с таким email уже существует");

        verify(registrationRequestRepository, never()).save(any());
    }

    @Test
    void approve_createsPendingPasswordUserOneTimeTokenAndSendsPasswordLink() {
        RegistrationRequest registration = pendingRegistration(10L, Role.ADMIN);
        when(registrationRequestRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(registration));
        when(userRepository.existsByEmailIgnoreCase("admin@bay.kz")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(55L);
            return user;
        });
        when(registrationRequestRepository.save(any(RegistrationRequest.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(authService.hashToken(anyString())).thenReturn("token-hash");
        when(passwordSetupTokenRepository.save(any(PasswordSetupToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(() -> SecurityUtils.currentUserIdOr(null)).thenReturn(1L);

            registrationService.approve(10L, new RegistrationDecisionRequest("ok"));

            ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
            verify(userRepository).save(userCaptor.capture());
            User createdUser = userCaptor.getValue();
            assertThat(createdUser.getEmail()).isEqualTo("admin@bay.kz");
            assertThat(createdUser.getRole()).isEqualTo(Role.ADMIN);
            assertThat(createdUser.getStatus()).isEqualTo(UserStatus.PENDING_PASSWORD);
            assertThat(createdUser.getTelegramChatId()).isEqualTo("12345");

            ArgumentCaptor<PasswordSetupToken> tokenCaptor = ArgumentCaptor.forClass(PasswordSetupToken.class);
            verify(passwordSetupTokenRepository).save(tokenCaptor.capture());
            assertThat(tokenCaptor.getValue().getUserId()).isEqualTo(55L);
            assertThat(tokenCaptor.getValue().getTokenHash()).isEqualTo("token-hash");
            assertThat(tokenCaptor.getValue().getExpiresAt()).isAfter(tokenCaptor.getValue().getCreatedAt());

            assertThat(registration.getStatus()).isEqualTo(RegistrationStatus.APPROVED);
            assertThat(registration.getProcessedByUserId()).isEqualTo(1L);
            assertThat(registration.getAdminComment()).isEqualTo("ok");
            verify(notifications).notifyUser(org.mockito.ArgumentMatchers.eq("12345"), org.mockito.ArgumentMatchers.contains("https://bay.example.com/password/setup?token="));
            verify(auditLogService).log(1L, "REGISTRATION_APPROVED", "REGISTRATION_REQUEST", 10L, "createdUserId=55");
        }
    }

    @Test
    void approve_rejectsAlreadyProcessedRequest() {
        RegistrationRequest registration = pendingRegistration(10L, Role.TRADER);
        registration.setStatus(RegistrationStatus.REJECTED);
        when(registrationRequestRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(registration));

        assertThatThrownBy(() -> registrationService.approve(10L, new RegistrationDecisionRequest(null)))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Заявка уже обработана");

        verify(userRepository, never()).save(any());
        verify(passwordSetupTokenRepository, never()).save(any());
    }

    @Test
    void reject_cannotOverwriteApprovedRequestOrEmitRejection() {
        RegistrationRequest registration = pendingRegistration(10L, Role.TRADER);
        registration.setStatus(RegistrationStatus.APPROVED);
        when(registrationRequestRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(registration));

        assertThatThrownBy(() -> registrationService.reject(10L, new RegistrationDecisionRequest("late")))
                .isInstanceOf(ApiException.class);
        assertThat(registration.getStatus()).isEqualTo(RegistrationStatus.APPROVED);
        verify(registrationRequestRepository, never()).save(any());
        org.mockito.Mockito.verifyNoInteractions(notifications, auditLogService, userRepository, passwordSetupTokenRepository);
    }

    @Test
    void reject_marksRequestRejectedNotifiesUserAndWritesAuditLog() {
        RegistrationRequest registration = pendingRegistration(10L, Role.TRADER);
        when(registrationRequestRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(registration));
        when(registrationRequestRepository.save(any(RegistrationRequest.class))).thenAnswer(invocation -> invocation.getArgument(0));

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(() -> SecurityUtils.currentUserIdOr(null)).thenReturn(1L);

            registrationService.reject(10L, new RegistrationDecisionRequest("нет мест"));

            assertThat(registration.getStatus()).isEqualTo(RegistrationStatus.REJECTED);
            assertThat(registration.getProcessedByUserId()).isEqualTo(1L);
            assertThat(registration.getAdminComment()).isEqualTo("нет мест");
            verify(notifications).notifyUser("12345", "Регистрация отклонена. Причина: нет мест");
            verify(auditLogService).log(1L, "REGISTRATION_REJECTED", "REGISTRATION_REQUEST", 10L, "нет мест");
        }
    }

    @Test
    void getPendingRequests_returnsOnlyPendingFromRepository() {
        RegistrationRequest registration = pendingRegistration(10L, Role.TRADER);
        when(registrationRequestRepository.findAllByStatusOrderByCreatedAtDesc(RegistrationStatus.PENDING)).thenReturn(List.of(registration));

        List<RegistrationRequestResponse> responses = registrationService.getPendingRequests();

        assertThat(responses).hasSize(1);
        assertThat(responses.getFirst().id()).isEqualTo(10L);
        assertThat(responses.getFirst().requestedRole()).isEqualTo(Role.TRADER);
    }


    @Test
    void getRequests_withoutStatusReturnsAllStatuses() {
        RegistrationRequest approved = pendingRegistration(11L, Role.ADMIN);
        approved.setStatus(RegistrationStatus.APPROVED);
        when(registrationRequestRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(approved));

        List<RegistrationRequestResponse> responses = registrationService.getRequests(null);

        assertThat(responses).hasSize(1);
        assertThat(responses.getFirst().status()).isEqualTo(RegistrationStatus.APPROVED);
    }

    private RegistrationRequest pendingRegistration(Long id, Role role) {
        RegistrationRequest registration = new RegistrationRequest();
        registration.setId(id);
        registration.setFullName("Admin Bay");
        registration.setPhone("+996700000000");
        registration.setEmail("admin@bay.kz");
        registration.setRequestedRole(role);
        registration.setStatus(RegistrationStatus.PENDING);
        registration.setTelegramChatId("12345");
        registration.setTelegramUserId("999");
        return registration;
    }
}
