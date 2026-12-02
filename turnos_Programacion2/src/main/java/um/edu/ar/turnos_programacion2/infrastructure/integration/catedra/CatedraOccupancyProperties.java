package um.edu.ar.turnos_programacion2.infrastructure.integration.catedra;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "app.catedra.rest")
public record CatedraOccupancyProperties(
    String baseUrl,
    String technicalJwt,
    Duration connectTimeout,
    Duration readTimeout
) {
    public CatedraOccupancyProperties {
        if (baseUrl == null) {
            baseUrl = "";
        }
        if (technicalJwt == null) {
            technicalJwt = "";
        }
        if (connectTimeout == null) {
            connectTimeout = Duration.ofSeconds(3);
        }
        if (readTimeout == null) {
            readTimeout = Duration.ofSeconds(5);
        }
        if (connectTimeout.isZero() || connectTimeout.isNegative()) {
            throw new IllegalArgumentException("CATEDRA_REST_CONNECT_TIMEOUT must be positive.");
        }
        if (readTimeout.isZero() || readTimeout.isNegative()) {
            throw new IllegalArgumentException("CATEDRA_REST_READ_TIMEOUT must be positive.");
        }
    }
}
