package kz.bay.parfume.service;

import kz.bay.parfume.dto.registration.RegistrationDecisionRequest;
import kz.bay.parfume.dto.registration.RegistrationRequestResponse;
import kz.bay.parfume.dto.registration.TelegramRegistrationRequest;
import kz.bay.parfume.entity.auth.PasswordSetupToken;
import kz.bay.parfume.entity.auth.RegistrationRequest;
import kz.bay.parfume.entity.auth.User;
import kz.bay.parfume.enums.RegistrationStatus;
import kz.bay.parfume.enums.UserStatus;
import kz.bay.parfume.exception.ApiException;
import kz.bay.parfume.repository.PasswordSetupTokenRepository;
import kz.bay.parfume.repository.RegistrationRequestRepository;
import kz.bay.parfume.repository.UserRepository;
import kz.bay.parfume.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RegistrationService {

    private final RegistrationRequestRepository registrationRequestRepository;
    private final UserRepository userRepository;
    private final PasswordSetupTokenRepository passwordSetupTokenRepository;
    private final AuthService authService;
    private final TelegramBotService telegramBotService;
    private final AuditLogService auditLogService;

    @Value("${app.frontend-origin}")
    private String frontendOrigin;

    @Transactional
    public RegistrationRequestResponse createFromTelegram(TelegramRegistrationRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new ApiException(HttpStatus.CONFLICT, "Пользователь с таким email уже существует");
        }
        if (registrationRequestRepository.existsByEmailIgnoreCaseAndStatus(request.email(), RegistrationStatus.PENDING)) {
            throw new ApiException(HttpStatus.CONFLICT, "Заявка с таким email уже ожидает проверки");
        }

        RegistrationRequest registration = new RegistrationRequest();
        registration.setFullName(request.fullName().trim());
        registration.setPhone(request.phone());
        registration.setEmail(request.email().trim().toLowerCase());
        registration.setRequestedRole(request.requestedRole());
        registration.setStatus(RegistrationStatus.PENDING);
        registration.setTelegramChatId(request.telegramChatId());
        registration.setTelegramUserId(request.telegramUserId());
        RegistrationRequest saved = registrationRequestRepository.save(registration);

        telegramBotService.notifyAdmins("Новая заявка на регистрацию: " + saved.getFullName() + " (" + saved.getRequestedRole() + ")");
        telegramBotService.notifyUser(saved.getTelegramChatId(), "Заявка отправлена на проверку ADMIN.");
        auditLogService.log(null, "REGISTRATION_REQUEST_CREATED", "REGISTRATION_REQUEST", saved.getId(), saved.getEmail());
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<RegistrationRequestResponse> getPendingRequests() {
        return registrationRequestRepository.findAllByStatusOrderByCreatedAtDesc(RegistrationStatus.PENDING).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public void approve(Long requestId, RegistrationDecisionRequest request) {
        RegistrationRequest registration = registrationRequestRepository.findById(requestId)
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
        registration.setStatus(RegistrationStatus.APPROVED);
        registration.setAdminComment(request.adminComment());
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

        String passwordLink = frontendOrigin + "/password/setup?token=" + rawToken;
        telegramBotService.notifyUser(registration.getTelegramChatId(), "Регистрация подтверждена. Создайте пароль: " + passwordLink);
        auditLogService.log(actorId, "REGISTRATION_APPROVED", "REGISTRATION_REQUEST", registration.getId(), "createdUserId=" + savedUser.getId());
    }

    @Transactional
    public void reject(Long requestId, RegistrationDecisionRequest request) {
        RegistrationRequest registration = registrationRequestRepository.findById(requestId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Заявка не найдена"));
        if (registration.getStatus() != RegistrationStatus.PENDING) {
            throw new ApiException(HttpStatus.CONFLICT, "Заявка уже обработана");
        }
        Long actorId = SecurityUtils.currentUserIdOr(null);
        registration.setStatus(RegistrationStatus.REJECTED);
        registration.setAdminComment(request.adminComment());
        registration.setProcessedAt(OffsetDateTime.now());
        registration.setProcessedByUserId(actorId);
        registrationRequestRepository.save(registration);

        telegramBotService.notifyUser(registration.getTelegramChatId(), "Регистрация отклонена." + (request.adminComment() == null ? "" : " Причина: " + request.adminComment()));
        auditLogService.log(actorId, "REGISTRATION_REJECTED", "REGISTRATION_REQUEST", registration.getId(), request.adminComment());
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
