package kz.bay.parfume.dto.auth;

import kz.bay.parfume.enums.Role;
import kz.bay.parfume.enums.UserStatus;

public record CurrentUserResponse(
        Long id,
        String fullName,
        String email,
        Role role,
        UserStatus status
) {
}
