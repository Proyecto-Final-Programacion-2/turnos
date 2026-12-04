package um.edu.ar.turnos_programacion2.infrastructure.integration.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.support.Acknowledgment;
import um.edu.ar.turnos_programacion2.application.reservation.PhoneRequestService;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class AppointmentActionsListenerTests {

    private final PhoneRequestService phoneRequestService = mock(PhoneRequestService.class);
    private final Acknowledgment acknowledgment = mock(Acknowledgment.class);
    private final ReservationOutcomeListener reservationOutcomeListener = mock(ReservationOutcomeListener.class);
    private final AppointmentActionsListener listener =
        new AppointmentActionsListener(
            new ObjectMapper().findAndRegisterModules(),
            phoneRequestService,
            reservationOutcomeListener
        );

    @Test
    void processesValidEventAndAcknowledgesAfterPersistence() {
        ConsumerRecord<String, String> record = record("process-a92b47d0", validPayload());

        listener.onAppointmentAction(record, acknowledgment);

        verify(phoneRequestService).process(
            org.mockito.ArgumentMatchers.argThat(event ->
                event.eventId().equals("request-event-8a31")
                    && event.reservationProcessId().equals("process-a92b47d0")
                    && event.requiredField().equals("PHONE_NUMBER"))
        );
        verify(acknowledgment).acknowledge();
    }

    @Test
    void rejectsMismatchedMessageKeyWithoutAcknowledging() {
        ConsumerRecord<String, String> record = record("wrong-process", validPayload());

        assertThatThrownBy(() ->
            listener.onAppointmentAction(record, acknowledgment))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("key");

        verify(phoneRequestService, never()).process(org.mockito.ArgumentMatchers.any());
        verify(acknowledgment, never()).acknowledge();
    }

    @Test
    void rejectsUnsupportedSchemaWithoutAcknowledging() {
        String payload = validPayload().replace("\"schemaVersion\": 1", "\"schemaVersion\": 2");

        assertThatThrownBy(() -> listener.onAppointmentAction(
            record("process-a92b47d0", payload),
            acknowledgment
        ))
            .isInstanceOf(IllegalArgumentException.class);

        verify(acknowledgment, never()).acknowledge();
    }

    @Test
    void routesOutcomeEventsToTheirHandlerOnTheSameConsumer() {
        ConsumerRecord<String, String> record = record("process-a92b47d0", """
            {
              "eventId": "confirmation-event-7d10",
              "eventType": "AppointmentConfirmed"
            }
            """);

        listener.onAppointmentAction(record, acknowledgment);

        verify(reservationOutcomeListener).onReservationOutcome(record, acknowledgment);
        verify(phoneRequestService, never()).process(org.mockito.ArgumentMatchers.any());
        verify(acknowledgment, never()).acknowledge();
    }

    private ConsumerRecord<String, String> record(String key, String payload) {
        return new ConsumerRecord<>("appointment-actions", 0, 0, key, payload);
    }

    private String validPayload() {
        return """
            {
              "eventId": "request-event-8a31",
              "eventType": "AdditionalInformationRequested",
              "reservationProcessId": "process-a92b47d0",
              "holdId": "hold-6c0c2f41",
              "requiredField": "PHONE_NUMBER",
              "message": "Ingrese un numero de telefono para continuar.",
              "expiresAt": "2026-09-10T14:44:50Z",
              "occurredAt": "2026-09-10T14:35:10Z",
              "schemaVersion": 1
            }
            """;
    }
}
