package um.edu.ar.turnos_programacion2.infrastructure.integration.catedra;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;
import um.edu.ar.turnos_programacion2.domain.reservation.exception.CatedraReservationException;
import um.edu.ar.turnos_programacion2.domain.reservation.port.out.CatedraCancellationPort;

import java.net.URI;
import java.time.Instant;

@Component
public class CatedraCancellationRestAdapter implements CatedraCancellationPort {

    private final RestClient restClient;
    private final CatedraOccupancyProperties properties;
    private final ObjectMapper objectMapper;

    public CatedraCancellationRestAdapter(
        RestClient catedraOccupancyRestClient,
        CatedraOccupancyProperties properties,
        ObjectMapper objectMapper
    ) {
        this.restClient = catedraOccupancyRestClient;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    public CancellationResult cancel(String reservationProcessId, String reason) {
        if (properties.baseUrl().isBlank() || properties.technicalJwt().isBlank()) {
            throw new CatedraReservationException(
                CatedraReservationException.Kind.UNAUTHORIZED,
                "CATEDRA_INTEGRATION_NOT_CONFIGURED",
                "Catedra REST integration is not configured."
            );
        }
        URI uri = UriComponentsBuilder.fromUriString(properties.baseUrl())
            .path("/api/appointments/{reservationProcessId}/cancel")
            .buildAndExpand(reservationProcessId)
            .toUri();
        try {
            CancellationResponse response = restClient.post()
                .uri(uri)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + properties.technicalJwt())
                .header(HttpHeaders.CONTENT_TYPE, "application/json")
                .body(new CancellationRequest(reason))
                .retrieve()
                .body(CancellationResponse.class);
            if (response == null
                || response.reservationProcessId() == null
                || response.status() == null
                || response.cancelledAt() == null) {
                throw new CatedraReservationException(
                    CatedraReservationException.Kind.INVALID_REQUEST,
                    "INVALID_CANCELLATION_RESPONSE",
                    "Catedra returned an incomplete cancellation."
                );
            }
            return new CancellationResult(
                response.reservationId(),
                response.reservationProcessId(),
                response.status(),
                response.cancelledAt()
            );
        } catch (RestClientResponseException exception) {
            throw mapCatedraError(exception);
        } catch (ResourceAccessException exception) {
            throw new CatedraReservationException(
                CatedraReservationException.Kind.UNAVAILABLE,
                "CATEDRA_UNAVAILABLE",
                "Catedra cancellation service could not be reached.",
                exception
            );
        } catch (CatedraReservationException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new CatedraReservationException(
                CatedraReservationException.Kind.INVALID_REQUEST,
                "INVALID_CANCELLATION_RESPONSE",
                "Catedra returned invalid cancellation data.",
                exception
            );
        }
    }

    private CatedraReservationException mapCatedraError(RestClientResponseException exception) {
        String code = "UNKNOWN_ERROR";
        try {
            JsonNode node = objectMapper.readTree(exception.getResponseBodyAsString());
            if (node.has("code")) {
                code = node.get("code").asText();
            }
        } catch (Exception ignored) {
        }
        CatedraReservationException.Kind kind = switch (code) {
            case "RESERVATION_NOT_FOUND" -> CatedraReservationException.Kind.PROFESSIONAL_NOT_FOUND;
            case "RESERVATION_OWNER_MISMATCH" -> CatedraReservationException.Kind.HOLD_OWNER_MISMATCH;
            case "RESERVATION_NOT_CANCELLABLE" ->
                CatedraReservationException.Kind.INVALID_REQUEST;
            default -> exception.getStatusCode().is4xxClientError()
                ? CatedraReservationException.Kind.INVALID_REQUEST
                : CatedraReservationException.Kind.UPSTREAM_ERROR;
        };
        return new CatedraReservationException(
            kind,
            code,
            "Catedra rejected the cancellation.",
            exception
        );
    }

    private record CancellationRequest(String reason) {
    }

    private record CancellationResponse(
        Long reservationId,
        String reservationProcessId,
        String status,
        Instant cancelledAt
    ) {
    }
}
