package kz.bay.parfume.modules.identity.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import kz.bay.parfume.shared.security.Role;

public record TelegramRegistrationRequest(
        @NotBlank @Size(max = 120) String fullName,
        @NotBlank @Size(max = 40) String phone,
        @Email @NotBlank @Size(max = 160) String email,
        @NotNull Role requestedRole,
        @NotBlank @Size(max = 64) String telegramChatId,
        @Size(max = 64) String telegramUserId
) {
}
