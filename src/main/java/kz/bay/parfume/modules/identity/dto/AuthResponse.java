package kz.bay.parfume.modules.identity.dto;

import java.time.OffsetDateTime;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        Long accessTokenExpiresInSeconds,
        OffsetDateTime refreshTokenExpiresAt,
        Long userId,
        String role,
        String fullName
) {
}
