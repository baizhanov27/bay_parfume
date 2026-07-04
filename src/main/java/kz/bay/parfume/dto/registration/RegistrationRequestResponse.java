package kz.bay.parfume.dto.registration;

import kz.bay.parfume.enums.RegistrationStatus;
import kz.bay.parfume.enums.Role;

import java.time.OffsetDateTime;

public record RegistrationRequestResponse(
        Long id,
        String fullName,
        String phone,
        String email,
        Role requestedRole,
        RegistrationStatus status,
        String telegramChatId,
        OffsetDateTime createdAt
) {
}
