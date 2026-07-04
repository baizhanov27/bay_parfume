package kz.bay.parfume.dto.auth;

import jakarta.validation.constraints.NotNull;
import kz.bay.parfume.enums.UserStatus;

public record UserStatusUpdateRequest(
        @NotNull UserStatus status,
        String reason
) {
}
