package kz.bay.parfume.platform.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.util.StringUtils;

public final class RequestUtils {

    private RequestUtils() {
    }

    public static String clientIp(HttpServletRequest request) {
        if (request == null) {
            return "unknown";
        }
        // Only the servlet container may resolve forwarded headers from explicitly trusted proxies.
        return truncate(request.getRemoteAddr(), 80);
    }

    public static String safeUserAgent(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        return truncate(request.getHeader("User-Agent"), 255);
    }

    private static String truncate(String value, int maxLength) {
        if (!StringUtils.hasText(value)) {
            return "unknown";
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
