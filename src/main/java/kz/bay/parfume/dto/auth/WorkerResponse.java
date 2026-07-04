package kz.bay.parfume.dto.auth;

import kz.bay.parfume.enums.Role;
import kz.bay.parfume.enums.UserStatus;

public record WorkerResponse(
        Long id,
        String fullName,
        String phone,
        String email,
        Role role,
        UserStatus status
) {
}
