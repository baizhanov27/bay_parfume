package kz.bay.parfume.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PasswordSetupRequest(
        @NotBlank String token,
        @NotBlank @Size(min = 8) String password
) {
}
