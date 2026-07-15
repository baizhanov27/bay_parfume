package kz.bay.parfume.dto.common;

import java.time.OffsetDateTime;
import java.util.Map;

public record ErrorResponse(
        OffsetDateTime timestamp,
        int status,
        String error,
        String code,
        String message,
        Map<String, String> details,
        String path
) {
}
