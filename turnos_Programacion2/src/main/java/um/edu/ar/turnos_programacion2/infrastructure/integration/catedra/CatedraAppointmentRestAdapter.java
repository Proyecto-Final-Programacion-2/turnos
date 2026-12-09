package um.edu.ar.turnos_programacion2.infrastructure.integration.catedra;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.JsonNode;
import um.edu.ar.turnos_programacion2.domain.reservation.AppointmentPage;
import um.edu.ar.turnos_programacion2.domain.reservation.CentralAppointment;
import um.edu.ar.turnos_programacion2.domain.reservation.port.out.CatedraAppointmentPort;
import um.edu.ar.turnos_programacion2.domain.reservation.exception.CatedraReservationException;

import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Component
public class CatedraAppointmentRestAdapter implements CatedraAppointmentPort {

    private static final Logger log = LoggerFactory.getLogger(CatedraAppointmentRestAdapter.class);

    private final RestClient restClient;
    private final CatedraOccupancyProperties properties;

    public CatedraAppointmentRestAdapter(
        RestClient catedraOccupancyRestClient,
        CatedraOccupancyProperties properties
    ) {
        this.restClient = catedraOccupancyRestClient;
        this.properties = properties;
    }

    @Override
    public AppointmentPage listAppointments(
        String externalPatientId,
        String status,
        LocalDate from,
        LocalDate to,
        int page,
        int size
    ) {
        if (properties.baseUrl().isBlank() || properties.technicalJwt().isBlank()) {
            throw new CatedraReservationException(
                CatedraReservationException.Kind.UNAUTHORIZED,
                "CATEDRA_INTEGRATION_NOT_CONFIGURED",
                "Catedra REST integration is not configured."
            );
        }
        UriComponentsBuilder builder = UriComponentsBuilder
            .fromUriString(properties.baseUrl())
            .path("/api/appointments")
            .queryParam("externalPatientId", externalPatientId)
            .queryParam("page", page)
            .queryParam("size", size);
        if (status != null) {
            builder.queryParam("status", status);
        }
        if (from != null) {
            builder.queryParam("from", from);
        }
        if (to != null) {
            builder.queryParam("to", to);
        }
        URI uri = builder.build().toUri();

        try {
            var response = restClient.get()
                .uri(uri)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + properties.technicalJwt())
                .retrieve()
                .body(JsonNode[].class);
            List<CentralAppointment> appointments = new ArrayList<>();
            if (response != null) {
                for (JsonNode item : response) {
                    appointments.add(toAppointment(item));
                }
            }
            int totalPages = appointments.isEmpty() ? 0 : (appointments.size() + size - 1) / size;
            return new AppointmentPage(appointments, page, size, appointments.size(), totalPages);
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == 403) {
                throw new CatedraReservationException(
                    CatedraReservationException.Kind.UNAUTHORIZED,
                    "STUDENT_INTEGRATION_NOT_FOUND",
                    "The technical JWT has no integration.",
                    exception
                );
            }
            throw new CatedraReservationException(
                CatedraReservationException.Kind.UPSTREAM_ERROR,
                "APPOINTMENTS_UPSTREAM_ERROR",
                "Catedra could not list appointments.",
                exception
            );
        } catch (ResourceAccessException exception) {
            throw new CatedraReservationException(
                CatedraReservationException.Kind.UNAVAILABLE,
                "CATEDRA_UNAVAILABLE",
                "Catedra appointments service could not be reached.",
                exception
            );
        } catch (RuntimeException exception) {
            log.warn(
                "Catedra returned an invalid appointment response (cause type: {}).",
                exception.getClass().getSimpleName()
            );
            throw new CatedraReservationException(
                CatedraReservationException.Kind.UPSTREAM_ERROR,
                "INVALID_APPOINTMENT_RESPONSE",
                "Catedra returned invalid appointment data.",
                exception
            );
        }
    }

    private CentralAppointment toAppointment(JsonNode item) {
        if (item == null
            || !item.has("reservationProcessId")
            || !item.has("externalPatientId")
            || !item.has("status")
            || !item.has("appointmentDate")
            || !item.has("startTime")
            || !item.has("endTime")) {
            throw new IllegalArgumentException("Incomplete appointment response.");
        }
        return new CentralAppointment(
            nullableLong(item, "reservationId"),
            item.get("reservationProcessId").asText(),
            item.get("externalPatientId").asText(),
            nullableLong(item, "professionalId"),
            textOrNull(item, "professionalFirstName"),
            textOrNull(item, "professionalLastName"),
            textOrNull(item, "patientFirstName"),
            textOrNull(item, "patientLastName"),
            textOrNull(item, "patientPhone"),
            item.get("status").asText(),
            LocalDate.parse(item.get("appointmentDate").asText()),
            LocalTime.parse(item.get("startTime").asText()),
            LocalTime.parse(item.get("endTime").asText()),
            nullableInstant(item, "createdAt"),
            nullableInstant(item, "confirmedAt"),
            nullableInstant(item, "cancelledAt"),
            textOrNull(item, "cancellationReason")
        );
    }

    private Long nullableLong(JsonNode item, String field) {
        return item.has(field) && !item.get(field).isNull()
            ? item.get(field).asLong()
            : null;
    }

    private String textOrNull(JsonNode item, String field) {
        return item.has(field) && !item.get(field).isNull()
            ? item.get(field).asText()
            : null;
    }

    private Instant nullableInstant(JsonNode item, String field) {
        String value = textOrNull(item, field);
        return value == null ? null : Instant.parse(value);
    }
}
