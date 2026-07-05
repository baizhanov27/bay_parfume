package kz.bay.parfume.service;

import kz.bay.parfume.dto.auth.AuthResponse;
import kz.bay.parfume.dto.auth.LoginRequest;
import kz.bay.parfume.dto.auth.PasswordSetupRequest;
import kz.bay.parfume.dto.auth.PasswordSetupTokenCheckResponse;
import kz.bay.parfume.entity.auth.PasswordSetupToken;
import kz.bay.parfume.entity.auth.User;
import kz.bay.parfume.enums.UserStatus;
import kz.bay.parfume.exception.ApiException;
import kz.bay.parfume.repository.PasswordSetupTokenRepository;
import kz.bay.parfume.repository.UserRepository;
import kz.bay.parfume.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.OffsetDateTime;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordSetupTokenRepository passwordSetupTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TelegramBotService telegramBotService;
    private final AuditLogService auditLogService;

    @Transactional
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.email())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Неверный email или пароль"));

        if (user.getStatus() == UserStatus.DISABLED) {
            telegramBotService.notifyAdmins("Попытка входа отключённого пользователя: " + user.getEmail());
            auditLogService.log(user.getId(), "LOGIN_DISABLED_USER", "USER", user.getId(), "Попытка входа отключённого пользователя");
            throw new ApiException(HttpStatus.FORBIDDEN, "Доступ пользователя отключён");
        }
        if (user.getStatus() == UserStatus.PENDING_PASSWORD || user.getPasswordHash() == null) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Сначала нужно создать пароль");
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Неверный email или пароль");
        }

        auditLogService.log(user.getId(), "LOGIN_SUCCESS", "USER", user.getId(), "Успешный вход в web-приложение");
        return new AuthResponse(
                jwtService.issueToken(user.getId(), user.getEmail(), user.getRole()),
                "Bearer",
                user.getRole().name(),
                user.getFullName()
        );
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
        PasswordSetupToken token = passwordSetupTokenRepository.findByTokenHashAndUsedAtIsNull(hashToken(request.token()))
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Ссылка для создания пароля недействительна"));
        if (token.getExpiresAt().isBefore(OffsetDateTime.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Срок действия ссылки истёк");
        }

        User user = userRepository.findById(token.getUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Пользователь не найден"));
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setStatus(UserStatus.ACTIVE);
        userRepository.save(user);

        token.setUsedAt(OffsetDateTime.now());
        passwordSetupTokenRepository.save(token);

        auditLogService.log(user.getId(), "PASSWORD_CREATED", "USER", user.getId(), "Пользователь создал пароль и активировал доступ");
        telegramBotService.notifyUser(user.getTelegramChatId(), "Пароль создан. Теперь можно войти в web-приложение BAY Parfume.");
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
