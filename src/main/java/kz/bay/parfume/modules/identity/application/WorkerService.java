package kz.bay.parfume.modules.identity.application;

import kz.bay.parfume.modules.audit.application.AuditLogService;
import kz.bay.parfume.shared.notification.NotificationGateway;

import kz.bay.parfume.modules.identity.dto.UserRoleUpdateRequest;
import kz.bay.parfume.modules.identity.dto.UserStatusUpdateRequest;
import kz.bay.parfume.modules.identity.dto.WorkerResponse;
import kz.bay.parfume.modules.identity.domain.User;
import kz.bay.parfume.shared.security.Role;
import kz.bay.parfume.modules.identity.domain.UserStatus;
import kz.bay.parfume.shared.exception.ApiException;
import kz.bay.parfume.modules.identity.persistence.UserRepository;
import kz.bay.parfume.shared.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class WorkerService {

    private final UserRepository userRepository;
    private final kz.bay.parfume.modules.identity.persistence.AdminInvariantLock adminInvariantLock;
    private final kz.bay.parfume.modules.identity.persistence.PasswordSetupTokenRepository passwordSetupTokenRepository;
    private final kz.bay.parfume.modules.identity.persistence.RefreshTokenRepository refreshTokenRepository;
    private final NotificationGateway notifications;
    private final AuditLogService auditLogService;

    @Transactional(readOnly = true)
    public List<WorkerResponse> findAll() {
        return userRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public WorkerResponse updateStatus(Long userId, UserStatusUpdateRequest request) {
        validateStatusTransitionRequest(request);

        adminInvariantLock.acquire();
        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Сотрудник не найден"));
        Long actorId = SecurityUtils.currentUserIdOr(null);

        if (request.status() == UserStatus.DISABLED) {
            preventSelfDisable(user, actorId);
            preventLastActiveAdminDisable(user);
        }

        UserStatus previousStatus = user.getStatus();
        // Re-enabling an account without a password must preserve setup eligibility.
        // ACTIVE would block both password setup and reissuing the setup link.
        user.setStatus(request.status() == UserStatus.ACTIVE && !StringUtils.hasText(user.getPasswordHash())
                ? UserStatus.PENDING_PASSWORD : request.status());
        User saved = userRepository.save(user);

        if (request.status() == UserStatus.DISABLED) {
            passwordSetupTokenRepository.deleteAllByUserId(userId);
            refreshTokenRepository.deleteAllByUserId(userId);
            notifications.notifyUser(saved.getTelegramChatId(), "Ваш доступ отключён." + formatReason(request.reason()));
        }
        auditLogService.log(actorId, "USER_STATUS_UPDATED", "USER", saved.getId(),
                "status=" + previousStatus + "->" + saved.getStatus() + "; reason=" + normalizeReason(request.reason()));
        return toResponse(saved);
    }


    @Transactional
    public WorkerResponse updateRole(Long userId, UserRoleUpdateRequest request) {
        adminInvariantLock.acquire();
        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Сотрудник не найден"));
        Long actorId = SecurityUtils.currentUserIdOr(null);

        if (actorId != null && actorId.equals(user.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "Нельзя изменить роль своего аккаунта. Попросите другого администратора выполнить это действие.");
        }
        if (user.getRole() == Role.ADMIN && request.role() != Role.ADMIN
                && user.getStatus() == UserStatus.ACTIVE
                && userRepository.countByRoleAndStatus(Role.ADMIN, UserStatus.ACTIVE) <= 1) {
            throw new ApiException(HttpStatus.CONFLICT, "Нельзя изменить роль последнего активного администратора. Сначала назначьте другого активного администратора.");
        }

        Role previousRole = user.getRole();
        user.setRole(request.role());
        User saved = userRepository.save(user);
        auditLogService.log(actorId, "USER_ROLE_UPDATED", "USER", saved.getId(),
                "role=" + previousRole + "->" + saved.getRole());
        return toResponse(saved);
    }

    private void validateStatusTransitionRequest(UserStatusUpdateRequest request) {
        if (request.status() == UserStatus.PENDING_PASSWORD) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "В этом разделе можно только включить или отключить сотрудника");
        }
        if (request.status() == UserStatus.DISABLED && !StringUtils.hasText(request.reason())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Укажите причину отключения сотрудника");
        }
    }

    private void preventSelfDisable(User user, Long actorId) {
        if (actorId != null && actorId.equals(user.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "Нельзя отключить свой аккаунт. Попросите другого администратора выполнить это действие.");
        }
    }

    private void preventLastActiveAdminDisable(User user) {
        if (user.getRole() == Role.ADMIN && user.getStatus() == UserStatus.ACTIVE
                && userRepository.countByRoleAndStatus(Role.ADMIN, UserStatus.ACTIVE) <= 1) {
            throw new ApiException(HttpStatus.CONFLICT, "Нельзя отключить последнего активного администратора. Сначала назначьте другого активного администратора.");
        }
    }

    private String formatReason(String reason) {
        return StringUtils.hasText(reason) ? " Причина: " + reason.trim() : "";
    }

    private String normalizeReason(String reason) {
        return StringUtils.hasText(reason) ? reason.trim() : "";
    }

    private WorkerResponse toResponse(User user) {
        return new WorkerResponse(
                user.getId(),
                user.getFullName(),
                user.getPhone(),
                user.getEmail(),
                user.getRole(),
                user.getStatus()
        );
    }
}
