package um.edu.ar.turnos_programacion2.infrastructure.integration.catedra;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;
import um.edu.ar.turnos_programacion2.domain.reservation.exception.CatedraReservationException;
import um.edu.ar.turnos_programacion2.domain.reservation.port.out.CatedraHoldPort;

import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

@Component
public class CatedraHoldRestAdapter implements CatedraHoldPort {

    private final RestClient restClient;
    private final CatedraOccupancyProperties properties;
    private final ObjectMapper objectMapper;

    public CatedraHoldRestAdapter(
        RestClient catedraOccupancyRestClient,
        CatedraOccupancyProperties properties,
        ObjectMapper objectMapper
    ) {
        this.restClient = catedraOccupancyRestClient;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    public HoldCreationResult createHold(
        long professionalId,
        LocalDate date,
        LocalTime startTime,
        String externalPatientId
    ) {
        validateTechnicalConfiguration();
        URI uri = UriComponentsBuilder.fromUriString(properties.baseUrl())
            .path("/api/appointment-holds")
            .build()
            .toUri();
        try {
            HoldCreationResponse response = restClient.post()
                .uri(uri)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + properties.technicalJwt())
                .header(HttpHeaders.CONTENT_TYPE, "application/json")
                .body(new HoldCreationRequest(
                    professionalId,
                    date,
                    formatStartTime(startTime),
                    externalPatientId
                ))
                .retrieve()
                .body(HoldCreationResponse.class);
            if (response == null
                || response.holdId() == null
                || response.reservationProcessId() == null
                || response.status() == null
                || response.expiresAt() == null) {
                throw new CatedraReservationException(
                    CatedraReservationException.Kind.INVALID_REQUEST,
                    "INVALID_RESPONSE",
                    "Catedra returned an incomplete hold."
                );
            }
            return new HoldCreationResult(
                response.holdId(),
                response.reservationProcessId(),
                response.status(),
                response.expiresAt()
            );
        } catch (RestClientResponseException exception) {
            throw mapCatedraError(exception);
        } catch (ResourceAccessException exception) {
            throw new CatedraReservationException(
                CatedraReservationException.Kind.UNAVAILABLE,
                "CATEDRA_UNAVAILABLE",
                "Catedra hold service could not be reached.",
                exception
            );
        } catch (CatedraReservationException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new CatedraReservationException(
                CatedraReservationException.Kind.INVALID_REQUEST,
                "INVALID_RESPONSE",
                "Catedra returned invalid hold data.",
                exception
            );
        }
    }

    @Override
    public InitialConfirmationResult confirmHold(
        String holdId,
        String externalPatientId,
        String patientFirstName,
        String patientLastName
    ) {
        validateTechnicalConfiguration();
        URI uri = UriComponentsBuilder.fromUriString(properties.baseUrl())
            .path("/api/appointment-holds/{holdId}/confirm")
            .buildAndExpand(holdId)
            .toUri();
        try {
            InitialConfirmationResponse response = restClient.post()
                .uri(uri)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + properties.technicalJwt())
                .header(HttpHeaders.CONTENT_TYPE, "application/json")
                .body(new InitialConfirmationRequest(
                    externalPatientId,
                    patientFirstName,
                    patientLastName
                ))
                .retrieve()
                .body(InitialConfirmationResponse.class);
            if (response == null
                || response.reservationProcessId() == null
                || response.status() == null
                || response.expiresAt() == null) {
                throw new CatedraReservationException(
                    CatedraReservationException.Kind.INVALID_REQUEST,
                    "INVALID_RESPONSE",
                    "Catedra returned an incomplete initial confirmation."
                );
            }
            return new InitialConfirmationResult(
                response.reservationProcessId(),
                response.status(),
                response.expiresAt()
            );
        } catch (RestClientResponseException exception) {
            throw mapCatedraError(exception);
        } catch (ResourceAccessException exception) {
            throw new CatedraReservationException(
                CatedraReservationException.Kind.UNAVAILABLE,
                "CATEDRA_UNAVAILABLE",
                "Catedra hold service could not be reached.",
                exception
            );
        } catch (CatedraReservationException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new CatedraReservationException(
                CatedraReservationException.Kind.INVALID_REQUEST,
                "INVALID_RESPONSE",
                "Catedra returned invalid confirmation data.",
                exception
            );
        }
    }

    private CatedraReservationException mapCatedraError(RestClientResponseException exception) {
        HttpStatusCode status = exception.getStatusCode();
        String code = extractCode(exception);
        CatedraReservationException.Kind kind = switch (code) {
            case "PROFESSIONAL_NOT_FOUND" -> CatedraReservationException.Kind.PROFESSIONAL_NOT_FOUND;
            case "PROFESSIONAL_DISABLED" -> CatedraReservationException.Kind.PROFESSIONAL_DISABLED;
            case "INVALID_SLOT" -> CatedraReservationException.Kind.INVALID_SLOT;
            case "SLOT_ALREADY_RESERVED" -> CatedraReservationException.Kind.SLOT_ALREADY_RESERVED;
            case "SLOT_ALREADY_HELD" -> CatedraReservationException.Kind.SLOT_ALREADY_HELD;
            case "HOLD_NOT_FOUND" -> CatedraReservationException.Kind.HOLD_NOT_FOUND;
            case "HOLD_EXPIRED" -> CatedraReservationException.Kind.HOLD_EXPIRED;
            case "HOLD_OWNER_MISMATCH" -> CatedraReservationException.Kind.HOLD_OWNER_MISMATCH;
            case "EXTERNAL_PATIENT_MISMATCH" -> CatedraReservationException.Kind.EXTERNAL_PATIENT_MISMATCH;
            case "RESERVATION_PROCESS_ALREADY_CONFIRMED" -> CatedraReservationException.Kind.ALREADY_CONFIRMED;
            default -> status.is4xxClientError()
                ? CatedraReservationException.Kind.INVALID_REQUEST
                : CatedraReservationException.Kind.UPSTREAM_ERROR;
        };
        return new CatedraReservationException(
            kind,
            code,
            "Catedra rejected the reservation operation.",
            exception
        );
    }

    private String extractCode(RestClientResponseException exception) {
        try {
            JsonNode node = objectMapper.readTree(exception.getResponseBodyAsString());
            JsonNode code = node.get("code");
            return code == null ? "UNKNOWN_ERROR" : code.asText("UNKNOWN_ERROR");
        } catch (Exception ignored) {
            return "UNKNOWN_ERROR";
        }
    }

    private void validateTechnicalConfiguration() {
        if (properties.baseUrl().isBlank()) {
            throw new CatedraReservationException(
                CatedraReservationException.Kind.INVALID_REQUEST,
                "CATEDRA_REST_BASE_URL",
                "CATEDRA_REST_BASE_URL is not configured."
            );
        }
        if (properties.technicalJwt().isBlank()) {
            throw new CatedraReservationException(
                CatedraReservationException.Kind.UNAUTHORIZED,
                "CATEDRA_TECHNICAL_JWT",
                "CATEDRA_TECHNICAL_JWT is not configured."
            );
        }
    }

    private String formatStartTime(LocalTime startTime) {
        return "%02d:%02d".formatted(startTime.getHour(), startTime.getMinute());
    }

    private record HoldCreationRequest(
        long professionalId,
        LocalDate date,
        String startTime,
        String externalPatientId
    ) {
    }

    private record HoldCreationResponse(
        String holdId,
        String reservationProcessId,
        String status,
        Instant expiresAt
    ) {
    }

    private record InitialConfirmationRequest(
        String externalPatientId,
        String patientFirstName,
        String patientLastName
    ) {
    }

    private record InitialConfirmationResponse(
        String reservationProcessId,
        String status,
        Instant expiresAt
    ) {
    }
}
