package um.edu.ar.turnos_programacion2.infrastructure.integration.catedra;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.response.MockRestResponseCreators;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class CatedraHoldRestAdapterTests {

    private MockRestServiceServer server;
    private CatedraHoldRestAdapter adapter;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        RestClient restClient = builder.build();
        ObjectMapper objectMapper = new ObjectMapper()
            .findAndRegisterModules()
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        adapter = new CatedraHoldRestAdapter(
            restClient,
            new CatedraOccupancyProperties(
                "http://catedra.test",
                "technical-jwt",
                Duration.ofSeconds(3),
                Duration.ofSeconds(5)
            ),
            objectMapper
        );
    }

    @Test
    void createsHoldAndThenConfirmsItInitially() {
        server.expect(requestTo("http://catedra.test/api/appointment-holds"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(header("Authorization", "Bearer technical-jwt"))
            .andExpect(content().json("""
                {
                  "professionalId": 15,
                  "date": "2026-12-07",
                  "startTime": "09:30",
                  "externalPatientId": "user-42"
                }
                """))
            .andRespond(withSuccess("""
                {
                  "holdId": "hold-123",
                  "reservationProcessId": "process-123",
                  "status": "HELD",
                  "expiresAt": "2026-12-07T15:00:00Z"
                }
                """, MediaType.APPLICATION_JSON));
        server.expect(requestTo("http://catedra.test/api/appointment-holds/hold-123/confirm"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(header("Authorization", "Bearer technical-jwt"))
            .andExpect(content().json("""
                {
                  "externalPatientId": "user-42",
                  "patientFirstName": "Juan",
                  "patientLastName": "Perez"
                }
                """))
            .andRespond(withSuccess("""
                {
                  "reservationProcessId": "process-123",
                  "status": "WAITING_FOR_PHONE",
                  "expiresAt": "2026-12-07T15:00:00Z"
                }
                """, MediaType.APPLICATION_JSON));

        var hold = adapter.createHold(
            15,
            LocalDate.of(2026, 12, 7),
            LocalTime.of(9, 30),
            "user-42"
        );
        var confirmation = adapter.confirmHold(
            hold.holdId(),
            "user-42",
            "Juan",
            "Perez"
        );

        assertThat(hold.holdId()).isEqualTo("hold-123");
        assertThat(confirmation.status()).isEqualTo("WAITING_FOR_PHONE");
        server.verify();
    }

    @Test
    void mapsCatedraHoldConflictCode() {
        server.expect(requestTo("http://catedra.test/api/appointment-holds"))
            .andRespond(MockRestResponseCreators.withStatus(org.springframework.http.HttpStatus.CONFLICT)
                .body("""
                    {"code":"SLOT_ALREADY_HELD","detail":"Slot already held"}
                    """)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON));

        assertThatThrownBy(() -> adapter.createHold(
            15,
            LocalDate.of(2026, 12, 7),
            LocalTime.of(9, 30),
            "user-42"
        ))
            .isInstanceOf(um.edu.ar.turnos_programacion2.domain.reservation.exception.CatedraReservationException.class)
            .extracting("code")
            .isEqualTo("SLOT_ALREADY_HELD");
        server.verify();
    }
}
