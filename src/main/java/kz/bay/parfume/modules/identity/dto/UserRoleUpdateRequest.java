package kz.bay.parfume.modules.identity.dto;

import jakarta.validation.constraints.NotNull;
import kz.bay.parfume.shared.security.Role;

public record UserRoleUpdateRequest(
        @NotNull Role role
) {
}
