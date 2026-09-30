package kz.bay.parfume.modules.audit.application;

import jakarta.servlet.http.HttpServletRequest;
import kz.bay.parfume.modules.audit.dto.AuditLogResponse;
import kz.bay.parfume.modules.audit.domain.AuditLog;
import kz.bay.parfume.modules.identity.domain.User;
import kz.bay.parfume.modules.audit.persistence.AuditLogRepository;
import kz.bay.parfume.modules.identity.persistence.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.OffsetDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;
    private final kz.bay.parfume.shared.notification.NotificationGateway notifications;

    @Transactional(readOnly = true)
    public List<AuditLogResponse> findAll() {
        return auditLogRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void log(Long actorUserId, String action, String entityType, Long entityId, String details) {
        AuditLog entry = new AuditLog();
        entry.setActorUserId(actorUserId);
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setDetails(details);
        enrichWithRequestContext(entry);
        entry.setCreatedAt(OffsetDateTime.now());
        auditLogRepository.save(entry);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logSecurityFailure(Long actorUserId, String action, String entityType, Long entityId, String details) {
        log(actorUserId, action, entityType, entityId, details);
        if("LOGIN_DISABLED_USER".equals(action)) notifications.notifyAdmins("Попытка входа отключённого пользователя #" + actorUserId);
    }

    private void enrichWithRequestContext(AuditLog entry) {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
            return;
        }
        HttpServletRequest request = attributes.getRequest();
        String ipAddress = request.getRemoteAddr();
        entry.setIpAddress(truncate(ipAddress, 80));
        entry.setUserAgent(truncate(request.getHeader("User-Agent"), 255));
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    private AuditLogResponse toResponse(AuditLog log) {
        User actor = log.getActorUserId() == null
                ? null
                : userRepository.findById(log.getActorUserId()).orElse(null);
        return new AuditLogResponse(
                log.getId(),
                log.getActorUserId(),
                actor == null ? null : actor.getFullName(),
                actor == null || actor.getRole() == null ? null : actor.getRole().name(),
                log.getAction(),
                log.getEntityType(),
                log.getEntityId(),
                log.getDetails(),
                log.getIpAddress(),
                log.getUserAgent(),
                log.getCreatedAt()
        );
    }
}
