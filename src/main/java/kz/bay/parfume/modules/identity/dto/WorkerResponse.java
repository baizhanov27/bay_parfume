package kz.bay.parfume.modules.identity.dto;

import kz.bay.parfume.shared.security.Role;
import kz.bay.parfume.modules.identity.domain.UserStatus;

public record WorkerResponse(
        Long id,
        String fullName,
        String phone,
        String email,
        Role role,
        UserStatus status
) {
}
