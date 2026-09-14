package kz.bay.parfume.modules.audit.dto;

import java.time.OffsetDateTime;

public record AuditLogResponse(
        Long id,
        Long actorUserId,
        String actorFullName,
        String actorRole,
        String action,
        String entityType,
        Long entityId,
        String details,
        String ipAddress,
        String userAgent,
        OffsetDateTime createdAt
) {
}
