package kz.bay.parfume.modules.identity.application;

import kz.bay.parfume.modules.audit.application.AuditLogService;
import kz.bay.parfume.shared.notification.NotificationGateway;

import kz.bay.parfume.modules.identity.dto.AuthResponse;
import kz.bay.parfume.modules.identity.dto.CurrentUserResponse;
import kz.bay.parfume.modules.identity.dto.LoginRequest;
import kz.bay.parfume.modules.identity.dto.LogoutRequest;
import kz.bay.parfume.modules.identity.dto.PasswordSetupRequest;
import kz.bay.parfume.modules.identity.dto.PasswordSetupTokenCheckResponse;
import kz.bay.parfume.modules.identity.dto.RefreshTokenRequest;
import kz.bay.parfume.modules.identity.domain.PasswordSetupToken;
import kz.bay.parfume.modules.identity.domain.RefreshToken;
import kz.bay.parfume.modules.identity.domain.User;
import kz.bay.parfume.modules.identity.domain.UserStatus;
import kz.bay.parfume.shared.exception.ApiException;
import kz.bay.parfume.modules.identity.persistence.PasswordSetupTokenRepository;
import kz.bay.parfume.modules.identity.persistence.RefreshTokenRepository;
import kz.bay.parfume.modules.identity.persistence.UserRepository;
import kz.bay.parfume.platform.security.JwtService;
import kz.bay.parfume.shared.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordSetupTokenRepository passwordSetupTokenRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final NotificationGateway notifications;
    private final AuditLogService auditLogService;
    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${app.jwt.refresh-ttl-days:30}")
    private Long refreshTtlDays;

    @Transactional
    public AuthResponse login(LoginRequest request) {
        kz.bay.parfume.shared.security.PasswordPolicy.requireBcryptLength(request.password());
        User user = userRepository.findByEmailForUpdate(request.email())
                .orElseThrow(() -> {
                    auditLogService.logSecurityFailure(null, "LOGIN_FAILED_UNKNOWN_EMAIL", "USER", null, normalizeEmail(request.email()));
                    return new ApiException(HttpStatus.UNAUTHORIZED, "Неверный email или пароль");
                });

        ensureUserCanAuthenticate(user);
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            auditLogService.logSecurityFailure(user.getId(), "LOGIN_FAILED_BAD_PASSWORD", "USER", user.getId(), "Неверный пароль");
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Неверный email или пароль");
        }

        auditLogService.log(user.getId(), "LOGIN_SUCCESS", "USER", user.getId(), "Успешный вход в web-приложение");
        return issueTokenPair(user);
    }

    @Transactional(noRollbackFor = RefreshReplayException.class)
    public AuthResponse refresh(RefreshTokenRequest request) {
        String tokenHash = hashToken(request.refreshToken());
        Long userId = refreshTokenRepository.findUserIdByTokenHash(tokenHash)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Refresh token недействителен"));
        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Пользователь не найден"));
        RefreshToken refreshToken = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Refresh token недействителен"));
        OffsetDateTime now = OffsetDateTime.now();
        if (refreshToken.isRevoked() && "ROTATED".equals(refreshToken.getRevokeReason())) {
            refreshTokenRepository.revokeFamily(refreshToken.getFamilyId(), now, "REPLAY");
            // Commit revocation even though the HTTP response is 401.
            throw new RefreshReplayException();
        }
        if (refreshToken.isRevoked() || refreshToken.isExpired(now)) {
            auditLogService.logSecurityFailure(refreshToken.getUserId(), "AUTH_REFRESH_TOKEN_REJECTED", "USER", refreshToken.getUserId(),
                    refreshToken.isRevoked() ? "Refresh token already revoked" : "Refresh token expired");
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Refresh token истёк или отозван");
        }

        ensureUserCanAuthenticate(user);

        refreshToken.setLastUsedAt(now);
        refreshToken.setRevokedAt(now);
        refreshToken.setRevokeReason("ROTATED");
        refreshTokenRepository.save(refreshToken);

        auditLogService.log(user.getId(), "AUTH_TOKEN_REFRESHED", "USER", user.getId(), "Refresh token rotated");
        return issueTokenPair(user, refreshToken.getFamilyId());
    }

    @Transactional
    public void logout(LogoutRequest request) {
        String hash = hashToken(request.refreshToken());
        refreshTokenRepository.findUserIdByTokenHash(hash).ifPresent(userId -> {
            userRepository.findByIdForUpdate(userId).orElseThrow();
            refreshTokenRepository.findByTokenHash(hash).ifPresent(token -> {
                refreshTokenRepository.revokeFamily(token.getFamilyId(), OffsetDateTime.now(), "LOGOUT");
                auditLogService.log(token.getUserId(), "LOGOUT", "USER", token.getUserId(), "Refresh token revoked");
            });
        });
    }

    @Transactional(readOnly = true)
    public CurrentUserResponse me() {
        Long userId = SecurityUtils.requireCurrentUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Пользователь не найден"));
        return new CurrentUserResponse(user.getId(), user.getFullName(), user.getEmail(), user.getRole(), user.getStatus());
    }

    @Transactional(readOnly = true)
    public PasswordSetupTokenCheckResponse checkPasswordSetupToken(String rawToken) {
        PasswordSetupToken token = passwordSetupTokenRepository.findByTokenHashAndUsedAtIsNull(hashToken(rawToken))
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Ссылка для создания пароля недействительна"));
        if (token.getExpiresAt().isBefore(OffsetDateTime.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Срок действия ссылки истёк");
        }
        return new PasswordSetupTokenCheckResponse(true, token.getExpiresAt());
    }

    @Transactional
    public void setupPassword(PasswordSetupRequest request) {
        kz.bay.parfume.shared.security.PasswordPolicy.requireBcryptLength(request.password());
        PasswordSetupToken token = passwordSetupTokenRepository.findByTokenHashAndUsedAtIsNull(hashToken(request.token()))
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Ссылка для создания пароля недействительна"));
        if (token.getExpiresAt().isBefore(OffsetDateTime.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Срок действия ссылки истёк");
        }

        User user = userRepository.findByIdForUpdate(token.getUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Пользователь не найден"));
        if (user.getStatus() != UserStatus.PENDING_PASSWORD) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Установка пароля недоступна для текущего статуса пользователя");
        }
        if (passwordSetupTokenRepository.consume(token.getTokenHash(), OffsetDateTime.now()) != 1) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Ссылка для создания пароля недействительна или истекла");
        }
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setStatus(UserStatus.ACTIVE);
        userRepository.save(user);

        refreshTokenRepository.deleteAllByUserId(user.getId());

        auditLogService.log(user.getId(), "PASSWORD_CREATED", "USER", user.getId(), "Пользователь создал пароль и активировал доступ");
        notifications.notifyUser(user.getTelegramChatId(), "Пароль создан. Теперь можно войти в web-приложение BAY Parfume.");
    }

    private void ensureUserCanAuthenticate(User user) {
        if (user.getStatus() == UserStatus.DISABLED) {
            auditLogService.logSecurityFailure(user.getId(), "LOGIN_DISABLED_USER", "USER", user.getId(), "Попытка входа отключённого пользователя");
            throw new ApiException(HttpStatus.FORBIDDEN, "Доступ пользователя отключён");
        }
        if (user.getStatus() == UserStatus.PENDING_PASSWORD || user.getPasswordHash() == null) {
            auditLogService.logSecurityFailure(user.getId(), "LOGIN_PENDING_PASSWORD", "USER", user.getId(), "Попытка входа без созданного пароля");
            throw new ApiException(HttpStatus.FORBIDDEN, "Сначала нужно создать пароль");
        }
    }

    private AuthResponse issueTokenPair(User user) {
        return issueTokenPair(user, java.util.UUID.randomUUID());
    }

    private AuthResponse issueTokenPair(User user, java.util.UUID familyId) {
        OffsetDateTime refreshExpiresAt = OffsetDateTime.now().plusDays(refreshTtlDays);
        String rawRefreshToken = generateRefreshToken();
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUserId(user.getId());
        refreshToken.setFamilyId(familyId);
        refreshToken.setTokenHash(hashToken(rawRefreshToken));
        refreshToken.setCreatedAt(OffsetDateTime.now());
        refreshToken.setExpiresAt(refreshExpiresAt);
        refreshTokenRepository.save(refreshToken);

        return new AuthResponse(
                jwtService.issueToken(user.getId(), user.getEmail(), user.getRole()),
                rawRefreshToken,
                "Bearer",
                jwtService.getTtlSeconds(),
                refreshExpiresAt,
                user.getId(),
                user.getRole().name(),
                user.getFullName()
        );
    }

    private static final class RefreshReplayException extends ApiException {
        private RefreshReplayException() {
            super(HttpStatus.UNAUTHORIZED, "Обнаружено повторное использование refresh token. Войдите заново.");
        }
    }

    private String generateRefreshToken() {
        byte[] bytes = new byte[48];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    public String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 недоступен", ex);
        }
    }
}
