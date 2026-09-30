package kz.bay.parfume.modules.identity.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @Email @NotBlank String email,
        @NotBlank String password
) {
    @com.fasterxml.jackson.annotation.JsonIgnore
    @jakarta.validation.constraints.AssertTrue(message = "Пароль должен занимать не более 72 байт UTF-8")
    public boolean isPasswordWithinByteLimit() {
        return kz.bay.parfume.shared.security.PasswordPolicy.fitsBcrypt(password);
    }
}
