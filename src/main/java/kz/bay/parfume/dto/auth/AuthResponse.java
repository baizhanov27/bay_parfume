package kz.bay.parfume.dto.auth;

public record AuthResponse(
        String accessToken,
        String tokenType,
        String role,
        String fullName
) {
}
