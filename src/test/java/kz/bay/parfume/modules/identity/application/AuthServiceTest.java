package kz.bay.parfume.modules.identity.application;

import kz.bay.parfume.modules.audit.application.AuditLogService;
import kz.bay.parfume.shared.notification.NotificationGateway;

import kz.bay.parfume.modules.identity.dto.AuthResponse;
import kz.bay.parfume.modules.identity.dto.LoginRequest;
import kz.bay.parfume.modules.identity.dto.LogoutRequest;
import kz.bay.parfume.modules.identity.dto.PasswordSetupRequest;
import kz.bay.parfume.modules.identity.dto.PasswordSetupTokenCheckResponse;
import kz.bay.parfume.modules.identity.dto.RefreshTokenRequest;
import kz.bay.parfume.modules.identity.domain.PasswordSetupToken;
import kz.bay.parfume.modules.identity.domain.RefreshToken;
import kz.bay.parfume.modules.identity.domain.User;
import kz.bay.parfume.shared.security.Role;
import kz.bay.parfume.modules.identity.domain.UserStatus;
import kz.bay.parfume.shared.exception.ApiException;
import kz.bay.parfume.modules.identity.persistence.PasswordSetupTokenRepository;
import kz.bay.parfume.modules.identity.persistence.RefreshTokenRepository;
import kz.bay.parfume.modules.identity.persistence.UserRepository;
import kz.bay.parfume.platform.security.JwtService;
import kz.bay.parfume.shared.security.SecurityUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordSetupTokenRepository passwordSetupTokenRepository;
    @Mock
    private RefreshTokenRepository refreshTokenRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;
    @Mock
    private NotificationGateway notifications;
    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private AuthService authService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authService, "refreshTtlDays", 30L);
    }

    @Test
    void login_returnsAccessAndRefreshToken() {
        User user = activeUser();
        when(userRepository.findByEmailForUpdate("admin@bay.kz")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", user.getPasswordHash())).thenReturn(true);
        when(jwtService.issueToken(1L, "admin@bay.kz", Role.ADMIN)).thenReturn("access-token");
        when(jwtService.getTtlSeconds()).thenReturn(3600L);
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AuthResponse response = authService.login(new LoginRequest("admin@bay.kz", "password123"));

        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(response.refreshToken()).isNotBlank();
        assertThat(response.accessTokenExpiresInSeconds()).isEqualTo(3600L);
        assertThat(response.role()).isEqualTo("ADMIN");
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void login_rejectsDisabledUserAndNotifiesAdmin() {
        User user = activeUser();
        user.setStatus(UserStatus.DISABLED);
        when(userRepository.findByEmailForUpdate("admin@bay.kz")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(new LoginRequest("admin@bay.kz", "password123")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Доступ пользователя отключён");
        verify(auditLogService).logSecurityFailure(org.mockito.ArgumentMatchers.eq(1L),org.mockito.ArgumentMatchers.eq("LOGIN_DISABLED_USER"),org.mockito.ArgumentMatchers.eq("USER"),org.mockito.ArgumentMatchers.eq(1L),org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void refresh_rotatesRefreshToken() {
        User user = activeUser();
        RefreshToken stored = new RefreshToken();
        stored.setId(77L);
        stored.setUserId(1L);
        stored.setTokenHash(authService.hashToken("refresh-token"));
        stored.setCreatedAt(OffsetDateTime.now().minusDays(1));
        stored.setExpiresAt(OffsetDateTime.now().plusDays(1));

        when(refreshTokenRepository.findUserIdByTokenHash(authService.hashToken("refresh-token"))).thenReturn(Optional.of(1L));
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(activeUser()));
        when(refreshTokenRepository.findByTokenHash(authService.hashToken("refresh-token"))).thenReturn(Optional.of(stored));
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(user));
        when(jwtService.issueToken(1L, "admin@bay.kz", Role.ADMIN)).thenReturn("new-access-token");
        when(jwtService.getTtlSeconds()).thenReturn(3600L);
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AuthResponse response = authService.refresh(new RefreshTokenRequest("refresh-token"));

        assertThat(response.accessToken()).isEqualTo("new-access-token");
        var saved = org.mockito.ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository, org.mockito.Mockito.times(2)).save(saved.capture());
        assertThat(saved.getAllValues().get(1).getFamilyId()).isEqualTo(stored.getFamilyId());
        assertThat(stored.getRevokedAt()).isNotNull();
        assertThat(stored.getRevokeReason()).isEqualTo("ROTATED");
    }


    @Test
    void login_rejectsPendingPasswordUser() {
        User user = activeUser();
        user.setStatus(UserStatus.PENDING_PASSWORD);
        when(userRepository.findByEmailForUpdate("admin@bay.kz")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(new LoginRequest("admin@bay.kz", "password123")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Сначала нужно создать пароль");
        verify(auditLogService).logSecurityFailure(1L, "LOGIN_PENDING_PASSWORD", "USER", 1L, "Попытка входа без созданного пароля");
    }

    @Test
    void refresh_rejectsExpiredRefreshToken() {
        RefreshToken stored = new RefreshToken();
        stored.setId(77L);
        stored.setUserId(1L);
        stored.setTokenHash(authService.hashToken("refresh-token"));
        stored.setCreatedAt(OffsetDateTime.now().minusDays(3));
        stored.setExpiresAt(OffsetDateTime.now().minusDays(1));
        when(refreshTokenRepository.findUserIdByTokenHash(authService.hashToken("refresh-token"))).thenReturn(Optional.of(1L));
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(activeUser()));
        when(refreshTokenRepository.findByTokenHash(authService.hashToken("refresh-token"))).thenReturn(Optional.of(stored));

        assertThatThrownBy(() -> authService.refresh(new RefreshTokenRequest("refresh-token")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Refresh token истёк или отозван");
    }

    @Test
    void logout_revokesStoredRefreshToken() {
        RefreshToken stored = new RefreshToken();
        stored.setId(77L);
        stored.setUserId(1L);
        stored.setTokenHash(authService.hashToken("refresh-token"));
        stored.setCreatedAt(OffsetDateTime.now().minusDays(1));
        stored.setExpiresAt(OffsetDateTime.now().plusDays(1));
        when(refreshTokenRepository.findUserIdByTokenHash(authService.hashToken("refresh-token"))).thenReturn(Optional.of(1L));
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(activeUser()));
        when(refreshTokenRepository.findByTokenHash(authService.hashToken("refresh-token"))).thenReturn(Optional.of(stored));

        authService.logout(new LogoutRequest("refresh-token"));

        verify(refreshTokenRepository).revokeFamily(org.mockito.ArgumentMatchers.eq(stored.getFamilyId()), any(), org.mockito.ArgumentMatchers.eq("LOGOUT"));
        verify(auditLogService).log(1L, "LOGOUT", "USER", 1L, "Refresh token revoked");
    }

    @Test
    void checkPasswordSetupToken_returnsValidResponseForUnusedToken() {
        PasswordSetupToken token = new PasswordSetupToken();
        token.setUserId(1L);
        token.setTokenHash(authService.hashToken("setup-token"));
        token.setCreatedAt(OffsetDateTime.now());
        token.setExpiresAt(OffsetDateTime.now().plusHours(1));
        when(passwordSetupTokenRepository.findByTokenHashAndUsedAtIsNull(authService.hashToken("setup-token"))).thenReturn(Optional.of(token));

        PasswordSetupTokenCheckResponse response = authService.checkPasswordSetupToken("setup-token");

        assertThat(response.valid()).isTrue();
        assertThat(response.expiresAt()).isEqualTo(token.getExpiresAt());
    }

    @Test
    void setupPassword_activatesUserMarksTokenUsedRevokesOldRefreshTokensAndNotifiesUser() {
        User user = activeUser();
        user.setStatus(UserStatus.PENDING_PASSWORD);
        user.setPasswordHash(null);
        user.setTelegramChatId("12345");
        PasswordSetupToken token = new PasswordSetupToken();
        token.setUserId(1L);
        token.setTokenHash(authService.hashToken("setup-token"));
        token.setCreatedAt(OffsetDateTime.now());
        token.setExpiresAt(OffsetDateTime.now().plusHours(1));
        when(passwordSetupTokenRepository.findByTokenHashAndUsedAtIsNull(authService.hashToken("setup-token"))).thenReturn(Optional.of(token));
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(user));
        when(passwordSetupTokenRepository.consume(any(), any())).thenReturn(1);
        when(passwordEncoder.encode("new-password")).thenReturn("encoded-password");

        authService.setupPassword(new PasswordSetupRequest("setup-token", "new-password"));

        assertThat(user.getPasswordHash()).isEqualTo("encoded-password");
        assertThat(user.getStatus()).isEqualTo(UserStatus.ACTIVE);
        verify(passwordSetupTokenRepository).consume(org.mockito.ArgumentMatchers.eq(token.getTokenHash()), any());
        verify(refreshTokenRepository).deleteAllByUserId(1L);
        verify(auditLogService).log(1L, "PASSWORD_CREATED", "USER", 1L, "Пользователь создал пароль и активировал доступ");
        verify(notifications).notifyUser("12345", "Пароль создан. Теперь можно войти в web-приложение BAY Parfume.");
    }

    @Test
    void me_returnsCurrentUserFromSecurityContext() {
        User user = activeUser();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class)) {
            security.when(SecurityUtils::requireCurrentUserId).thenReturn(1L);

            var response = authService.me();

            assertThat(response.id()).isEqualTo(1L);
            assertThat(response.email()).isEqualTo("admin@bay.kz");
            assertThat(response.role()).isEqualTo(Role.ADMIN);
            assertThat(response.status()).isEqualTo(UserStatus.ACTIVE);
        }
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.EnumSource(value = UserStatus.class, names = {"DISABLED", "ACTIVE"})
    void setupPassword_rejectsNonPendingUserWithoutChangingPassword(UserStatus status) {
        User user = activeUser();
        user.setStatus(status);
        PasswordSetupToken token = setupToken();
        when(passwordSetupTokenRepository.findByTokenHashAndUsedAtIsNull(token.getTokenHash()))
                .thenReturn(Optional.of(token));
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(user));
        assertThatThrownBy(() -> authService.setupPassword(new PasswordSetupRequest("setup-token", "new-password")))
                .isInstanceOf(ApiException.class);
        assertThat(user.getStatus()).isEqualTo(status);
        assertThat(user.getPasswordHash()).isEqualTo("hash");
        org.mockito.Mockito.verifyNoInteractions(passwordEncoder, refreshTokenRepository, notifications);
        verify(passwordSetupTokenRepository, org.mockito.Mockito.never()).consume(any(), any());
    }

    @Test
    void setupPassword_rejectsAlreadyConsumedOrExpiredToken() {
        User user = activeUser();
        user.setStatus(UserStatus.PENDING_PASSWORD);
        PasswordSetupToken token = setupToken();
        when(passwordSetupTokenRepository.findByTokenHashAndUsedAtIsNull(token.getTokenHash()))
                .thenReturn(Optional.of(token));
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(user));
        when(passwordSetupTokenRepository.consume(any(), any())).thenReturn(0);
        assertThatThrownBy(() -> authService.setupPassword(new PasswordSetupRequest("setup-token", "new-password")))
                .isInstanceOf(ApiException.class);
        assertThat(user.getStatus()).isEqualTo(UserStatus.PENDING_PASSWORD);
        assertThat(user.getPasswordHash()).isEqualTo("hash");
        org.mockito.Mockito.verifyNoInteractions(passwordEncoder, refreshTokenRepository, notifications);
    }

    private PasswordSetupToken setupToken() {
        PasswordSetupToken token = new PasswordSetupToken();
        token.setUserId(1L);
        token.setTokenHash(authService.hashToken("setup-token"));
        token.setExpiresAt(OffsetDateTime.now().plusHours(1));
        return token;
    }

    @Test
    void refresh_replayRevokesEntireFamilyWithoutIssuingTokens() {
        RefreshToken token = new RefreshToken();
        token.setUserId(1L);
        token.setRevokedAt(OffsetDateTime.now());
        token.setRevokeReason("ROTATED");
        when(refreshTokenRepository.findUserIdByTokenHash(any())).thenReturn(Optional.of(1L));
        when(userRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(activeUser()));
        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.of(token));
        assertThatThrownBy(() -> authService.refresh(new RefreshTokenRequest("old-token")))
                .isInstanceOf(ApiException.class);
        verify(refreshTokenRepository).revokeFamily(org.mockito.ArgumentMatchers.eq(token.getFamilyId()), any(), org.mockito.ArgumentMatchers.eq("REPLAY"));
        org.mockito.Mockito.verifyNoInteractions(jwtService);
        verify(refreshTokenRepository, org.mockito.Mockito.never()).save(any());
    }

    private User activeUser() {
        User user = new User();
        user.setId(1L);
        user.setFullName("BAY Admin");
        user.setEmail("admin@bay.kz");
        user.setPasswordHash("hash");
        user.setRole(Role.ADMIN);
        user.setStatus(UserStatus.ACTIVE);
        return user;
    }
}
