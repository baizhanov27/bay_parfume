package kz.bay.parfume.dto.registration;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import kz.bay.parfume.enums.Role;

public record TelegramRegistrationRequest(
        @NotBlank String fullName,
        String phone,
        @Email @NotBlank String email,
        @NotNull Role requestedRole,
        @NotBlank String telegramChatId
) {
}
