package kz.bay.parfume.modules.identity.dto;

import kz.bay.parfume.modules.identity.domain.RegistrationStatus;
import kz.bay.parfume.shared.security.Role;

import java.time.OffsetDateTime;

public record RegistrationRequestResponse(
        Long id,
        String fullName,
        String phone,
        String email,
        Role requestedRole,
        RegistrationStatus status,
        String telegramChatId,
        String telegramUserId,
        String adminComment,
        OffsetDateTime createdAt,
        OffsetDateTime processedAt,
        Long processedByUserId
) {
}
