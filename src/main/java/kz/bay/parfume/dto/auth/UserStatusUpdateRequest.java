package kz.bay.parfume.dto.auth;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import kz.bay.parfume.enums.UserStatus;

public record UserStatusUpdateRequest(
        @NotNull UserStatus status,
        @Size(max = 500) String reason
) {
}
