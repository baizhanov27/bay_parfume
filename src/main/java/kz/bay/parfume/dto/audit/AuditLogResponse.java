package kz.bay.parfume.dto.audit;

import java.time.OffsetDateTime;

public record AuditLogResponse(
        Long id,
        Long actorUserId,
        String action,
        String entityType,
        Long entityId,
        String details,
        String ipAddress,
        String userAgent,
        OffsetDateTime createdAt
) {
}
