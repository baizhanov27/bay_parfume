package kz.bay.parfume.modules.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PasswordSetupRequest(
        @NotBlank String token,
        @NotBlank @Size(min = 8) String password
) {
    @com.fasterxml.jackson.annotation.JsonIgnore
    @jakarta.validation.constraints.AssertTrue(message = "Пароль должен занимать не более 72 байт UTF-8")
    public boolean isPasswordWithinByteLimit() {
        return kz.bay.parfume.shared.security.PasswordPolicy.fitsBcrypt(password);
    }
}
