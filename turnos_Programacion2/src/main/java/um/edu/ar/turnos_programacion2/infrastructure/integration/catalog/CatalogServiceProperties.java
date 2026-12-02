package um.edu.ar.turnos_programacion2.infrastructure.integration.catalog;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.catalog")
public record CatalogServiceProperties(
    String baseUrl,
    java.time.Duration connectTimeout,
    java.time.Duration readTimeout
) {
    public CatalogServiceProperties {
        if (baseUrl == null) {
            baseUrl = "";
        }
        if (connectTimeout == null) {
            connectTimeout = java.time.Duration.ofSeconds(3);
        }
        if (readTimeout == null) {
            readTimeout = java.time.Duration.ofSeconds(5);
        }
        if (connectTimeout == null || connectTimeout.isZero() || connectTimeout.isNegative()) {
            throw new IllegalArgumentException("Catalog connect timeout must be positive.");
        }
        if (readTimeout == null || readTimeout.isZero() || readTimeout.isNegative()) {
            throw new IllegalArgumentException("Catalog read timeout must be positive.");
        }
    }
}
