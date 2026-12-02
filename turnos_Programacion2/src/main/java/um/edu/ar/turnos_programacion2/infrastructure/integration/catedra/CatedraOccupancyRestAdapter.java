package um.edu.ar.turnos_programacion2.infrastructure.integration.catedra;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;
import um.edu.ar.turnos_programacion2.domain.availability.AppointmentOccupancy;
import um.edu.ar.turnos_programacion2.domain.availability.AvailabilityPorts.OccupancyReadPort;
import um.edu.ar.turnos_programacion2.domain.availability.OccupancyStatus;
import um.edu.ar.turnos_programacion2.domain.catalog.CatalogServiceException;

import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Component
public class CatedraOccupancyRestAdapter implements OccupancyReadPort {

    private final RestClient restClient;
    private final CatedraOccupancyProperties properties;

    public CatedraOccupancyRestAdapter(
        RestClient catedraOccupancyRestClient,
        CatedraOccupancyProperties properties
    ) {
        this.restClient = catedraOccupancyRestClient;
        this.properties = properties;
    }

    @Override
    public List<AppointmentOccupancy> readOccupancies(
        long professionalId,
        LocalDate from,
        LocalDate to
    ) {
        if (professionalId < 1) {
            throw new CatalogServiceException(
                CatalogServiceException.Kind.INVALID_REQUEST,
                "professionalId must be positive."
            );
        }
        if (from == null || to == null || to.isBefore(from)) {
            throw new CatalogServiceException(
                CatalogServiceException.Kind.INVALID_REQUEST,
                "The occupancy date range is invalid."
            );
        }
        if (properties.baseUrl().isBlank()) {
            throw new CatalogServiceException(
                CatalogServiceException.Kind.INVALID_RESPONSE,
                "CATEDRA_REST_BASE_URL is not configured."
            );
        }
        if (properties.technicalJwt().isBlank()) {
            throw new CatalogServiceException(
                CatalogServiceException.Kind.UNAUTHORIZED,
                "CATEDRA_TECHNICAL_JWT is not configured."
            );
        }

        URI uri = UriComponentsBuilder.fromUriString(properties.baseUrl())
            .path("/api/appointment-occupancies")
            .queryParam("professionalId", professionalId)
            .queryParam("from", from)
            .queryParam("to", to)
            .build()
            .toUri();
        try {
            OccupancyResponse response = restClient.get()
                .uri(uri)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + properties.technicalJwt())
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, (request, httpResponse) -> {
                    throw new RestClientResponseException(
                        "Catedra occupancy request rejected.",
                        httpResponse.getStatusCode().value(),
                        httpResponse.getStatusText(),
                        httpResponse.getHeaders(),
                        null,
                        null
                    );
                })
                .body(OccupancyResponse.class);
            if (response == null
                || response.occupancies() == null
                || response.professionalId() == null
                || response.professionalId() != professionalId) {
                throw new CatalogServiceException(
                    CatalogServiceException.Kind.INVALID_RESPONSE,
                    "Catedra returned invalid occupancy data."
                );
            }
            return response.occupancies().stream()
                .map(this::toDomain)
                .toList();
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == 401
                || exception.getStatusCode().value() == 403) {
                throw new CatalogServiceException(
                    CatalogServiceException.Kind.UNAUTHORIZED,
                    "Catedra rejected the technical JWT.",
                    exception
                );
            }
            if (exception.getStatusCode().is4xxClientError()) {
                throw new CatalogServiceException(
                    CatalogServiceException.Kind.INVALID_REQUEST,
                    "Catedra rejected the occupancy date range or professional.",
                    exception
                );
            }
            throw new CatalogServiceException(
                CatalogServiceException.Kind.UPSTREAM_ERROR,
                "Catedra returned an upstream occupancy error.",
                exception
            );
        } catch (ResourceAccessException exception) {
            throw new CatalogServiceException(
                CatalogServiceException.Kind.UNAVAILABLE,
                "Catedra occupancy service could not be reached.",
                exception
            );
        } catch (CatalogServiceException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new CatalogServiceException(
                CatalogServiceException.Kind.INVALID_RESPONSE,
                "Catedra returned invalid occupancy data.",
                exception
            );
        }
    }

    private AppointmentOccupancy toDomain(OccupancyItemResponse response) {
        OccupancyStatus status;
        try {
            status = OccupancyStatus.valueOf(response.status());
        } catch (RuntimeException exception) {
            throw new CatalogServiceException(
                CatalogServiceException.Kind.INVALID_RESPONSE,
                "Catedra returned an invalid occupancy status.",
                exception
            );
        }
        return new AppointmentOccupancy(
            response.date(),
            response.startTime(),
            status,
            response.expiresAt()
        );
    }

    private record OccupancyResponse(
        Long professionalId,
        LocalDate from,
        LocalDate to,
        List<OccupancyItemResponse> occupancies
    ) {
    }

    private record OccupancyItemResponse(
        LocalDate date,
        LocalTime startTime,
        String status,
        Instant expiresAt
    ) {
    }
}
