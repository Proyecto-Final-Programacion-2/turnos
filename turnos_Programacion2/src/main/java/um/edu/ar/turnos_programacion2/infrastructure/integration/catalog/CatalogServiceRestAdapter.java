package um.edu.ar.turnos_programacion2.infrastructure.integration.catalog;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;
import um.edu.ar.turnos_programacion2.domain.catalog.CatalogProfessional;
import um.edu.ar.turnos_programacion2.domain.catalog.CatalogServiceException;
import um.edu.ar.turnos_programacion2.domain.catalog.CatalogServicePort;
import um.edu.ar.turnos_programacion2.domain.catalog.CatalogWeeklySchedule;

import java.net.URI;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Component
public class CatalogServiceRestAdapter implements CatalogServicePort {

    private final RestClient restClient;
    private final CatalogServiceProperties properties;

    public CatalogServiceRestAdapter(RestClient catalogRestClient, CatalogServiceProperties properties) {
        this.restClient = catalogRestClient;
        this.properties = properties;
    }

    @Override
    public Optional<CatalogProfessional> findProfessional(long professionalId, String accessToken) {
        if (professionalId < 1) {
            throw new CatalogServiceException(
                CatalogServiceException.Kind.INVALID_REQUEST,
                "Professional id must be positive."
            );
        }
        if (accessToken == null || accessToken.isBlank()) {
            throw new CatalogServiceException(
                CatalogServiceException.Kind.UNAUTHORIZED,
                "A user access token is required."
            );
        }

        URI uri = UriComponentsBuilder.fromUriString(properties.baseUrl())
            .path("/api/professionals/{professionalId}")
            .buildAndExpand(professionalId)
            .toUri();
        try {
            if (properties.baseUrl() == null || properties.baseUrl().isBlank()) {
                throw new CatalogServiceException(
                    CatalogServiceException.Kind.INVALID_RESPONSE,
                    "Catalog base URL is not configured."
                );
            }
            ProfessionalResponse response = restClient.get()
                .uri(uri)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, (request, httpResponse) ->
                    {
                        throw new RestClientResponseException(
                            "Catalog request rejected.",
                            httpResponse.getStatusCode().value(),
                            httpResponse.getStatusText(),
                            httpResponse.getHeaders(),
                            null,
                            null
                        );
                    })
                .body(ProfessionalResponse.class);
            if (response == null) {
                throw new CatalogServiceException(
                    CatalogServiceException.Kind.INVALID_RESPONSE,
                    "Catalog returned an empty professional response."
                );
            }
            return Optional.of(toDomain(response));
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == 404) {
                return Optional.empty();
            }
            if (exception.getStatusCode().value() == 401
                || exception.getStatusCode().value() == 403) {
                throw new CatalogServiceException(
                    CatalogServiceException.Kind.UNAUTHORIZED,
                    "Catalog rejected the user access token.",
                    exception
                );
            }
            if (exception.getStatusCode().is4xxClientError()) {
                throw new CatalogServiceException(
                    CatalogServiceException.Kind.INVALID_REQUEST,
                    "Catalog rejected the professional request.",
                    exception
                );
            }
            throw new CatalogServiceException(
                CatalogServiceException.Kind.UPSTREAM_ERROR,
                "Catalog returned an upstream error.",
                exception
            );
        } catch (ResourceAccessException exception) {
            throw new CatalogServiceException(
                CatalogServiceException.Kind.UNAVAILABLE,
                "Catalog service could not be reached.",
                exception
            );
        } catch (RuntimeException exception) {
            throw new CatalogServiceException(
                CatalogServiceException.Kind.INVALID_RESPONSE,
                "Catalog returned invalid professional data.",
                exception
            );
        }
    }

    private CatalogProfessional toDomain(ProfessionalResponse response) {
        try {
            return new CatalogProfessional(
                response.id(),
                response.categoryId(),
                response.categoryName(),
                response.firstName(),
                response.lastName(),
                response.enabled(),
                response.schedules().stream()
                    .map(schedule -> new CatalogWeeklySchedule(
                        schedule.id(),
                        schedule.professionalId(),
                        schedule.dayOfWeek(),
                        schedule.startTime(),
                        schedule.endTime(),
                        schedule.slotDurationMinutes(),
                        schedule.enabled()
                    ))
                    .toList()
            );
        } catch (RuntimeException exception) {
            throw new CatalogServiceException(
                CatalogServiceException.Kind.INVALID_RESPONSE,
                "Catalog returned invalid professional data.",
                exception
            );
        }
    }

    private record ProfessionalResponse(
        Long id,
        Long categoryId,
        String categoryName,
        String firstName,
        String lastName,
        boolean enabled,
        List<ScheduleResponse> schedules
    ) {
    }

    private record ScheduleResponse(
        Long id,
        Long professionalId,
        DayOfWeek dayOfWeek,
        LocalTime startTime,
        LocalTime endTime,
        int slotDurationMinutes,
        boolean enabled
    ) {
    }
}
