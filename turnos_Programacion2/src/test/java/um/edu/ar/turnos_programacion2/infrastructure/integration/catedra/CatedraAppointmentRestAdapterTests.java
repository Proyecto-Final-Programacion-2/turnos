package um.edu.ar.turnos_programacion2.infrastructure.integration.catedra;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import um.edu.ar.turnos_programacion2.domain.reservation.exception.CatedraReservationException;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class CatedraAppointmentRestAdapterTests {

    private MockRestServiceServer server;
    private CatedraAppointmentRestAdapter adapter;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        adapter = new CatedraAppointmentRestAdapter(
            builder.build(),
            new CatedraOccupancyProperties(
                "http://catedra.test",
                "technical-jwt",
                Duration.ofSeconds(3),
                Duration.ofSeconds(5)
            )
        );
    }

    @Test
    void listsAppointmentsUsingTheOfficialArrayResponseContract() {
        server.expect(requestTo(
                "http://catedra.test/api/appointments"
                    + "?externalPatientId=user-42&page=0&size=20"))
            .andExpect(method(HttpMethod.GET))
            .andExpect(header("Authorization", "Bearer technical-jwt"))
            .andRespond(withSuccess("""
                [
                  {
                    "reservationId": 8251,
                    "reservationProcessId": "process-a92b47d0",
                    "externalPatientId": "user-42",
                    "professionalId": 15,
                    "professionalFirstName": "Ana",
                    "professionalLastName": "Gomez",
                    "patientFirstName": "Juan",
                    "patientLastName": "Perez",
                    "patientPhone": "+5492615551234",
                    "status": "FAILED",
                    "appointmentDate": "2026-12-09",
                    "startTime": "12:30:00",
                    "endTime": "13:00:00",
                    "createdAt": "2026-12-04T20:29:54.631574Z",
                    "confirmedAt": null,
                    "cancelledAt": null,
                    "cancellationReason": null
                  }
                ]
                """, MediaType.APPLICATION_JSON));

        var result = adapter.listAppointments("user-42", null, null, null, 0, 20);

        assertThat(result.content()).singleElement().satisfies(appointment -> {
            assertThat(appointment.status()).isEqualTo("FAILED");
            assertThat(appointment.appointmentDate()).isEqualTo(LocalDate.parse("2026-12-09"));
            assertThat(appointment.startTime()).isEqualTo(LocalTime.parse("12:30:00"));
            assertThat(appointment.endTime()).isEqualTo(LocalTime.parse("13:00:00"));
            assertThat(appointment.confirmedAt()).isNull();
            assertThat(appointment.cancelledAt()).isNull();
        });
        server.verify();
    }

    @Test
    void classifiesMalformedAppointmentResponseAsUpstreamFailure() {
        server.expect(requestTo(
                "http://catedra.test/api/appointments"
                    + "?externalPatientId=user-42&page=0&size=20"))
            .andRespond(withSuccess("""
                [{"reservationProcessId":"process-1"}]
                """, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() ->
            adapter.listAppointments("user-42", null, null, null, 0, 20)
        )
            .isInstanceOf(CatedraReservationException.class)
            .satisfies(exception -> {
                var catedraException = (CatedraReservationException) exception;
                assertThat(catedraException.kind())
                    .isEqualTo(CatedraReservationException.Kind.UPSTREAM_ERROR);
                assertThat(catedraException.code()).isEqualTo("INVALID_APPOINTMENT_RESPONSE");
            });
        server.verify();
    }
}
