package kz.bay.parfume.dto.auth;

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
