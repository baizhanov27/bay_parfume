package kz.bay.parfume.shared.security;

import kz.bay.parfume.shared.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static Optional<AuthenticatedUser> currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AuthenticatedUser user)) {
            return Optional.empty();
        }
        return Optional.of(user);
    }

    public static Long currentUserIdOr(Long fallbackUserId) {
        return currentUser().map(AuthenticatedUser::id).orElse(fallbackUserId);
    }

    public static AuthenticatedUser requireCurrentUser() {
        return currentUser()
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Требуется авторизация"));
    }

    public static Long requireCurrentUserId() {
        return requireCurrentUser().id();
    }
}
