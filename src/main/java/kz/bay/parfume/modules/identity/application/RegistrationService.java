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
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class RegistrationService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[+0-9 ()-]{7,40}$");

    private final RegistrationRequestRepository registrationRequestRepository;
    private final UserRepository userRepository;
    private final PasswordSetupTokenRepository passwordSetupTokenRepository;
    private final AuthService authService;
    private final NotificationGateway notifications;
    private final AuditLogService auditLogService;

    @Value("${app.frontend-origin}")
    private String frontendOrigin;

    @Transactional(noRollbackFor = ApiException.class)
    public RegistrationRequestResponse createFromTelegram(TelegramRegistrationRequest request) {
        validateTelegramRegistrationRequest(request);

        String email = normalizeEmail(request.email());
        String fullName = request.fullName().trim();
        String phone = request.phone().trim();
        String telegramChatId = request.telegramChatId().trim();
        String telegramUserId = StringUtils.hasText(request.telegramUserId()) ? request.telegramUserId().trim() : null;

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Пользователь с таким email уже существует");
        }
        if (registrationRequestRepository.existsByEmailIgnoreCaseAndStatus(email, RegistrationStatus.PENDING)) {
            throw new ApiException(HttpStatus.CONFLICT, "Заявка с таким email уже ожидает проверки");
        }

        RegistrationRequest registration = new RegistrationRequest();
        registration.setFullName(fullName);
        registration.setPhone(phone);
        registration.setEmail(email);
        registration.setRequestedRole(request.requestedRole());
        registration.setStatus(RegistrationStatus.PENDING);
        registration.setTelegramChatId(telegramChatId);
        registration.setTelegramUserId(telegramUserId);
        RegistrationRequest saved = registrationRequestRepository.save(registration);

        notifications.notifyAdmins("Новая заявка на регистрацию: " + saved.getFullName() + " (" + saved.getRequestedRole() + ")");
        notifications.notifyUser(saved.getTelegramChatId(), "Заявка отправлена на проверку ADMIN.");
        auditLogService.log(null, "REGISTRATION_REQUEST_CREATED", "REGISTRATION_REQUEST", saved.getId(), saved.getEmail());
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<RegistrationRequestResponse> getRequests(RegistrationStatus status) {
        List<RegistrationRequest> requests = status == null
                ? registrationRequestRepository.findAllByOrderByCreatedAtDesc()
                : registrationRequestRepository.findAllByStatusOrderByCreatedAtDesc(status);
        return requests.stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RegistrationRequestResponse> getPendingRequests() {
        return getRequests(RegistrationStatus.PENDING);
    }

    @Transactional
    public void approve(Long requestId, RegistrationDecisionRequest request) {
        RegistrationRequest registration = registrationRequestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Заявка не найдена"));
        if (registration.getStatus() != RegistrationStatus.PENDING) {
            throw new ApiException(HttpStatus.CONFLICT, "Заявка уже обработана");
        }
        if (userRepository.existsByEmailIgnoreCase(registration.getEmail())) {
            throw new ApiException(HttpStatus.CONFLICT, "Пользователь с таким email уже существует");
        }

        User user = new User();
        user.setFullName(registration.getFullName());
        user.setPhone(registration.getPhone());
        user.setEmail(registration.getEmail().toLowerCase());
        user.setRole(registration.getRequestedRole());
        user.setStatus(UserStatus.PENDING_PASSWORD);
        user.setTelegramChatId(registration.getTelegramChatId());
        User savedUser = userRepository.save(user);

        Long actorId = SecurityUtils.currentUserIdOr(null);
        String adminComment = normalizeComment(request.adminComment());
        registration.setStatus(RegistrationStatus.APPROVED);
        registration.setAdminComment(adminComment);
        registration.setProcessedAt(OffsetDateTime.now());
        registration.setProcessedByUserId(actorId);
        registrationRequestRepository.save(registration);

        String rawToken = UUID.randomUUID().toString() + UUID.randomUUID();
        PasswordSetupToken token = new PasswordSetupToken();
        token.setUserId(savedUser.getId());
        token.setTokenHash(authService.hashToken(rawToken));
        token.setCreatedAt(OffsetDateTime.now());
        token.setExpiresAt(OffsetDateTime.now().plusHours(24));
        passwordSetupTokenRepository.save(token);

        String passwordLink = buildPasswordSetupLink(rawToken);
        notifications.notifyUser(registration.getTelegramChatId(), "Регистрация подтверждена. Создайте пароль:\n" + passwordLink);
        auditLogService.log(actorId, "REGISTRATION_APPROVED", "REGISTRATION_REQUEST", registration.getId(), "createdUserId=" + savedUser.getId());
    }

    @Transactional
    public void reject(Long requestId, RegistrationDecisionRequest request) {
        RegistrationRequest registration = registrationRequestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Заявка не найдена"));
        if (registration.getStatus() != RegistrationStatus.PENDING) {
            throw new ApiException(HttpStatus.CONFLICT, "Заявка уже обработана");
        }
        Long actorId = SecurityUtils.currentUserIdOr(null);
        String adminComment = normalizeComment(request.adminComment());
        registration.setStatus(RegistrationStatus.REJECTED);
        registration.setAdminComment(adminComment);
        registration.setProcessedAt(OffsetDateTime.now());
        registration.setProcessedByUserId(actorId);
        registrationRequestRepository.save(registration);

        notifications.notifyUser(registration.getTelegramChatId(), "Регистрация отклонена." + (adminComment == null ? "" : " Причина: " + adminComment));
        auditLogService.log(actorId, "REGISTRATION_REJECTED", "REGISTRATION_REQUEST", registration.getId(), adminComment);
    }

    @Transactional
    public void reissuePasswordSetup(Long userId) {
        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Сотрудник не найден"));
        if (user.getStatus() != UserStatus.PENDING_PASSWORD) throw new ApiException(HttpStatus.CONFLICT, "Ссылка доступна только до активации аккаунта");
        if (!StringUtils.hasText(user.getTelegramChatId())) throw new ApiException(HttpStatus.CONFLICT, "У сотрудника нет Telegram chat ID");
        passwordSetupTokenRepository.deleteAllByUserId(userId);
        String rawToken = UUID.randomUUID().toString() + UUID.randomUUID();
        PasswordSetupToken token = new PasswordSetupToken();
        token.setUserId(userId); token.setTokenHash(authService.hashToken(rawToken));
        token.setCreatedAt(OffsetDateTime.now()); token.setExpiresAt(OffsetDateTime.now().plusHours(24));
        passwordSetupTokenRepository.save(token);
        notifications.notifyUser(user.getTelegramChatId(), "Новая ссылка для создания пароля: " + buildPasswordSetupLink(rawToken));
        auditLogService.log(SecurityUtils.currentUserIdOr(null), "PASSWORD_SETUP_REISSUED", "USER", userId, "Previous setup tokens revoked");
    }

    private String buildPasswordSetupLink(String rawToken) {
        String origin = resolvePublicFrontendOrigin();
        return origin + "/password/setup?token=" + rawToken;
    }

    private String resolvePublicFrontendOrigin() {
        if (!StringUtils.hasText(frontendOrigin)) {
            return "http://localhost:5174";
        }
        String origin = frontendOrigin.split(",")[0].trim();
        while (origin.endsWith("/")) {
            origin = origin.substring(0, origin.length() - 1);
        }
        return StringUtils.hasText(origin) ? origin : "http://localhost:5174";
    }

    private void validateTelegramRegistrationRequest(TelegramRegistrationRequest request) {
        if (request == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Данные регистрации не переданы");
        }
        if (!kz.bay.parfume.shared.validation.RegistrationFields.validName(request.fullName())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Имя должно быть от 3 до 120 символов");
        }
        if (!StringUtils.hasText(request.phone()) || !PHONE_PATTERN.matcher(request.phone().trim()).matches()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Телефон выглядит некорректно");
        }
        if (!kz.bay.parfume.shared.validation.RegistrationFields.validEmail(request.email())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Email выглядит некорректно");
        }
        if (request.requestedRole() != Role.ADMIN && request.requestedRole() != Role.TRADER) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Роль должна быть ADMIN или TRADER");
        }
        if (!StringUtils.hasText(request.telegramChatId()) || request.telegramChatId().trim().length() > 64) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Telegram chat id не передан или слишком длинный");
        }
        if (StringUtils.hasText(request.telegramUserId()) && request.telegramUserId().trim().length() > 64) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Telegram user id слишком длинный");
        }
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    private String normalizeComment(String comment) {
        return StringUtils.hasText(comment) ? comment.trim() : null;
    }

    private RegistrationRequestResponse toResponse(RegistrationRequest request) {
        return new RegistrationRequestResponse(
                request.getId(),
                request.getFullName(),
                request.getPhone(),
                request.getEmail(),
                request.getRequestedRole(),
                request.getStatus(),
                request.getTelegramChatId(),
                request.getTelegramUserId(),
                request.getAdminComment(),
                request.getCreatedAt(),
                request.getProcessedAt(),
                request.getProcessedByUserId()
        );
    }
}
