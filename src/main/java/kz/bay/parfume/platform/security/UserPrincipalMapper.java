package kz.bay.parfume.platform.security;

import kz.bay.parfume.modules.identity.domain.User;
import kz.bay.parfume.modules.identity.domain.UserStatus;
import kz.bay.parfume.shared.security.AuthenticatedUser;

/** Converts persistence state at the authentication boundary. */
public final class UserPrincipalMapper {
    private UserPrincipalMapper() {
    }

    public static AuthenticatedUser from(User user) {
        return new AuthenticatedUser(user.getId(), user.getFullName(), user.getEmail(),
                user.getPasswordHash(), user.getRole(), user.getStatus() == UserStatus.ACTIVE,
                user.getStatus() != UserStatus.DISABLED);
    }
}
