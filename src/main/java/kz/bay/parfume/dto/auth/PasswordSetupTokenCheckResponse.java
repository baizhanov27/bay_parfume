package kz.bay.parfume.dto.auth;

import java.time.OffsetDateTime;

public record PasswordSetupTokenCheckResponse(
        boolean valid,
        OffsetDateTime expiresAt
) {
}
