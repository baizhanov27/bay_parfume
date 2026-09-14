package kz.bay.parfume.modules.identity.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import kz.bay.parfume.modules.identity.domain.UserStatus;

public record UserStatusUpdateRequest(
        @NotNull UserStatus status,
        @Size(max = 500) String reason
) {
}
