package kz.bay.parfume.shared.util;

import kz.bay.parfume.shared.exception.ApiException;
import org.springframework.http.HttpStatus;

import java.util.Base64;
import java.util.Set;

public final class ImageDataUrlValidator {

    private static final int MAX_BYTES = 5 * 1024 * 1024;
    private static final Set<String> ALLOWED_PREFIXES = Set.of(
            "data:image/jpeg;base64,",
            "data:image/png;base64,",
            "data:image/webp;base64,"
    );

    private ImageDataUrlValidator() {
    }

    public static String validateAndNormalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim();
        String prefix = ALLOWED_PREFIXES.stream()
                .filter(normalized::startsWith)
                .findFirst()
                .orElseThrow(() -> new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "Разрешены только JPEG, PNG и WebP изображения"
                ));
        try {
            byte[] decoded = Base64.getDecoder().decode(normalized.substring(prefix.length()));
            if (decoded.length == 0 || decoded.length > MAX_BYTES) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Фото должно быть непустым и не больше 5 МБ");
            }
        } catch (IllegalArgumentException exception) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Фото содержит некорректные Base64-данные");
        }
        return normalized;
    }
}
