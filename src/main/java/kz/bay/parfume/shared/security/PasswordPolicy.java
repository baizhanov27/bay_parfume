package kz.bay.parfume.shared.security;

import java.nio.charset.StandardCharsets;
import kz.bay.parfume.shared.exception.ApiException;
import org.springframework.http.HttpStatus;

public final class PasswordPolicy {
    private PasswordPolicy() { }

    public static boolean fitsBcrypt(String password) {
        return password == null || password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    public static void requireBcryptLength(String password) {
        if (!fitsBcrypt(password)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Пароль должен занимать не более 72 байт UTF-8");
        }
    }
}
