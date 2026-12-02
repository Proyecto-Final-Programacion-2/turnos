package um.edu.ar.turnos_programacion2.infrastructure.integration.catalog;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.response.MockRestResponseCreators;
import org.springframework.web.client.RestClient;
import um.edu.ar.turnos_programacion2.domain.catalog.CatalogProfessional;
import um.edu.ar.turnos_programacion2.domain.catalog.CatalogServiceException;

import java.time.Duration;
import java.time.DayOfWeek;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class CatalogServiceRestAdapterTests {

    private RestClient restClient;
    private MockRestServiceServer server;
    private CatalogServiceRestAdapter adapter;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        restClient = builder.build();
        adapter = new CatalogServiceRestAdapter(
            restClient,
            new CatalogServiceProperties(
                "http://catalogo.test",
                Duration.ofSeconds(3),
                Duration.ofSeconds(5)
            )
        );
    }

    @Test
    void forwardsUserJwtAndMapsProfessionalAndSchedules() {
        server.expect(requestTo("http://catalogo.test/api/professionals/15"))
            .andExpect(method(HttpMethod.GET))
            .andExpect(header("Authorization", "Bearer valid-user-jwt"))
            .andRespond(withSuccess("""
                {
                  "id": 15,
                  "categoryId": 1,
                  "categoryName": "Clinica medica",
                  "firstName": "Ana",
                  "lastName": "Gomez",
                  "enabled": true,
                  "schedules": [
                    {
                      "id": 21,
                      "professionalId": 15,
                      "dayOfWeek": "MONDAY",
                      "startTime": "09:00:00",
                      "endTime": "12:00:00",
                      "slotDurationMinutes": 30,
                      "enabled": true
                    }
                  ]
                }
                """, MediaType.APPLICATION_JSON));

        Optional<CatalogProfessional> result =
            adapter.findProfessional(15, "valid-user-jwt");

        assertThat(result).isPresent();
        assertThat(result.orElseThrow().enabled()).isTrue();
        assertThat(result.orElseThrow().schedules()).singleElement()
            .satisfies(schedule -> {
                assertThat(schedule.dayOfWeek()).isEqualTo(DayOfWeek.MONDAY);
                assertThat(schedule.slotDurationMinutes()).isEqualTo(30);
            });
        server.verify();
    }

    @Test
    void mapsNotFoundToEmptyResultAndRejectsUnauthorized() {
        server.expect(requestTo("http://catalogo.test/api/professionals/404"))
            .andRespond(MockRestResponseCreators.withStatus(org.springframework.http.HttpStatus.NOT_FOUND));

        assertThat(adapter.findProfessional(404, "valid-user-jwt")).isEmpty();
        server.verify();

        assertThatThrownBy(() -> adapter.findProfessional(15, ""))
            .isInstanceOf(CatalogServiceException.class)
            .extracting("kind")
            .isEqualTo(CatalogServiceException.Kind.UNAUTHORIZED);
    }

    @Test
    void mapsCatalogServerFailureToTypedUpstreamException() {
        server.expect(requestTo("http://catalogo.test/api/professionals/15"))
            .andRespond(MockRestResponseCreators.withStatus(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR));

        assertThatThrownBy(() -> adapter.findProfessional(15, "valid-user-jwt"))
            .isInstanceOf(CatalogServiceException.class)
            .extracting("kind")
            .isEqualTo(CatalogServiceException.Kind.UPSTREAM_ERROR);
        server.verify();
    }
}
