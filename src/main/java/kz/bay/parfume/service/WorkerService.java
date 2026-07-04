package kz.bay.parfume.service;

import kz.bay.parfume.dto.auth.UserStatusUpdateRequest;
import kz.bay.parfume.dto.auth.WorkerResponse;
import kz.bay.parfume.entity.auth.User;
import kz.bay.parfume.enums.UserStatus;
import kz.bay.parfume.exception.ApiException;
import kz.bay.parfume.repository.UserRepository;
import kz.bay.parfume.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class WorkerService {

    private final UserRepository userRepository;
    private final TelegramBotService telegramBotService;
    private final AuditLogService auditLogService;

    @Transactional(readOnly = true)
    public List<WorkerResponse> findAll() {
        return userRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public WorkerResponse updateStatus(Long userId, UserStatusUpdateRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Сотрудник не найден"));
        user.setStatus(request.status());
        User saved = userRepository.save(user);

        if (request.status() == UserStatus.DISABLED) {
            telegramBotService.notifyUser(saved.getTelegramChatId(), "Ваш доступ отключён." + (request.reason() == null ? "" : " Причина: " + request.reason()));
        }
        auditLogService.log(SecurityUtils.currentUserIdOr(null), "USER_STATUS_UPDATED", "USER", saved.getId(), "status=" + saved.getStatus() + "; reason=" + request.reason());
        return toResponse(saved);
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
