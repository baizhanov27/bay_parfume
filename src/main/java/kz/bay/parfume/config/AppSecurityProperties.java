package kz.bay.parfume.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppSecurityProperties(
        boolean productionMode
) {
}
