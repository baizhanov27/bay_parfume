package kz.bay.parfume.dto.auth;

import jakarta.validation.constraints.NotNull;
import kz.bay.parfume.enums.Role;

public record UserRoleUpdateRequest(
        @NotNull Role role
) {
}
