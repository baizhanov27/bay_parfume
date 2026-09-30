package kz.bay.parfume.platform.config;

import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 2)
@RequiredArgsConstructor
public class ProductionTransportValidator implements ApplicationRunner {
    private final AppSecurityProperties security;
    @Value("${app.frontend-origin}")
    private String frontendOrigin;
    @Value("${app.cors.allowed-origins}")
    private String corsOrigins;

    @Override
    public void run(ApplicationArguments args) {
        if (!security.productionMode()) return;
        requireHttpsOrigin(frontendOrigin);
        for (String origin : corsOrigins.split(",", -1)) requireHttpsOrigin(origin.trim());
    }

    private void requireHttpsOrigin(String origin) {
        try {
            URI uri = URI.create(origin);
            if ("https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null
                    && uri.getUserInfo() == null && uri.getQuery() == null && uri.getFragment() == null
                    && (uri.getPath() == null || uri.getPath().isEmpty())) return;
        } catch (IllegalArgumentException ignored) {
            // Report the configuration name without echoing its potentially sensitive value.
        }
        throw new IllegalStateException("FRONTEND_ORIGIN и CORS_ALLOWED_ORIGINS должны содержать HTTPS origins без пути");
    }
}
