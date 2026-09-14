package kz.bay.parfume.modules.identity.dto;

import java.time.OffsetDateTime;

public record PasswordSetupTokenCheckResponse(
        boolean valid,
        OffsetDateTime expiresAt
) {
}
