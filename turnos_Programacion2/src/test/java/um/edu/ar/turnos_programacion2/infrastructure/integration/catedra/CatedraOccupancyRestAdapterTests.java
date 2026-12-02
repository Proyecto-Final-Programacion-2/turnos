package um.edu.ar.turnos_programacion2.infrastructure.integration.catedra;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.response.MockRestResponseCreators;
import org.springframework.web.client.RestClient;
import um.edu.ar.turnos_programacion2.domain.availability.AppointmentOccupancy;
import um.edu.ar.turnos_programacion2.domain.availability.OccupancyStatus;
import um.edu.ar.turnos_programacion2.domain.catalog.CatalogServiceException;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class CatedraOccupancyRestAdapterTests {

    private RestClient restClient;
    private MockRestServiceServer server;
    private CatedraOccupancyRestAdapter adapter;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        restClient = builder.build();
        adapter = new CatedraOccupancyRestAdapter(
            restClient,
            new CatedraOccupancyProperties(
                "http://catedra.test",
                "technical-jwt",
                Duration.ofSeconds(3),
                Duration.ofSeconds(5)
            )
        );
    }

    @Test
    void readsConfirmedAndHeldOccupanciesWithTechnicalJwt() {
        LocalDate date = LocalDate.of(2026, 12, 7);
        server.expect(requestTo(
                "http://catedra.test/api/appointment-occupancies"
                    + "?professionalId=15&from=2026-12-07&to=2026-12-07"))
            .andExpect(method(HttpMethod.GET))
            .andExpect(header("Authorization", "Bearer technical-jwt"))
            .andRespond(withSuccess("""
                {
                  "professionalId": 15,
                  "from": "2026-12-07",
                  "to": "2026-12-07",
                  "occupancies": [
                    {
                      "date": "2026-12-07",
                      "startTime": "09:00:00",
                      "status": "CONFIRMED",
                      "expiresAt": null
                    },
                    {
                      "date": "2026-12-07",
                      "startTime": "09:30:00",
                      "status": "HELD",
                      "expiresAt": "2026-12-07T14:44:50Z"
                    }
                  ]
                }
                """, MediaType.APPLICATION_JSON));

        List<AppointmentOccupancy> result =
            adapter.readOccupancies(15, date, date);

        assertThat(result).hasSize(2);
        assertThat(result).extracting(AppointmentOccupancy::status)
            .containsExactly(OccupancyStatus.CONFIRMED, OccupancyStatus.HELD);
        server.verify();
    }

    @Test
    void rejectsInvalidRangeAndMapsUnauthorized() {
        assertThatThrownBy(() -> adapter.readOccupancies(
            15,
            LocalDate.of(2026, 12, 8),
            LocalDate.of(2026, 12, 7)
        ))
            .isInstanceOf(CatalogServiceException.class)
            .extracting("kind")
            .isEqualTo(CatalogServiceException.Kind.INVALID_REQUEST);

        server.expect(requestTo(
                "http://catedra.test/api/appointment-occupancies"
                    + "?professionalId=15&from=2026-12-07&to=2026-12-07"))
            .andRespond(MockRestResponseCreators.withStatus(
                org.springframework.http.HttpStatus.UNAUTHORIZED
            ));

        assertThatThrownBy(() -> adapter.readOccupancies(
            15,
            LocalDate.of(2026, 12, 7),
            LocalDate.of(2026, 12, 7)
        ))
            .isInstanceOf(CatalogServiceException.class)
            .extracting("kind")
            .isEqualTo(CatalogServiceException.Kind.UNAUTHORIZED);
        server.verify();
    }
}
