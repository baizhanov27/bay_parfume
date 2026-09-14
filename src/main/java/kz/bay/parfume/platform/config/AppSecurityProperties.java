package kz.bay.parfume.platform.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppSecurityProperties(
        boolean productionMode
) {
}
