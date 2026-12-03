package um.edu.ar.turnos_programacion2.infrastructure.integration.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.support.Acknowledgment;
import um.edu.ar.turnos_programacion2.application.reservation.ReservationOutcomeStore;
import um.edu.ar.turnos_programacion2.domain.reservation.model.ReservationStatus;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReservationOutcomeListenerTests {

    private final ReservationOutcomeStore store = mock(ReservationOutcomeStore.class);
    private final Acknowledgment acknowledgment = mock(Acknowledgment.class);
    private final ReservationOutcomeListener listener =
        new ReservationOutcomeListener(new ObjectMapper().findAndRegisterModules(), store);

    @Test
    void appliesConfirmedOutcomeAndAcknowledges() {
        ConsumerRecord<String, String> record = record("""
            {
              "eventId": "confirmation-event-7d10",
              "eventType": "AppointmentConfirmed",
              "groupId": "proyecto-test",
              "reservationProcessId": "process-a92b47d0",
              "holdId": "hold-6c0c2f41",
              "requestEventId": "request-event-8a31",
              "reservationId": 8251,
              "schemaVersion": 1
            }
            """);
        when(store.isEventProcessed("confirmation-event-7d10")).thenReturn(false);

        listener.onReservationOutcome(record, acknowledgment);

        verify(store).apply(
            "confirmation-event-7d10",
            "AppointmentConfirmed",
            "process-a92b47d0",
            "hold-6c0c2f41",
            "request-event-8a31",
            ReservationStatus.CONFIRMED,
            8251L
        );
        verify(acknowledgment).acknowledge();
    }

    @Test
    void duplicateOutcomeAcknowledgesWithoutApplyingAgain() {
        ConsumerRecord<String, String> record = record("""
            {
              "eventId": "rejection-event-7d11",
              "eventType": "AdditionalInformationRejected",
              "reservationProcessId": "process-a92b47d0",
              "holdId": "hold-6c0c2f41",
              "requestEventId": "request-event-8a31",
              "schemaVersion": 1
            }
            """);
        when(store.isEventProcessed("rejection-event-7d11")).thenReturn(true);

        listener.onReservationOutcome(record, acknowledgment);

        verify(store, never()).apply(
            org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.any()
        );
        verify(acknowledgment).acknowledge();
    }

    @Test
    void rejectsMismatchedKeyWithoutAcknowledging() {
        ConsumerRecord<String, String> record =
            new ConsumerRecord<>("appointment-actions", 0, 0, "wrong-process", """
                {
                  "eventId": "process-event-7d12",
                  "eventType": "AppointmentProcessExpired",
                  "reservationProcessId": "process-a92b47d0",
                  "holdId": "hold-6c0c2f41",
                  "requestEventId": "request-event-8a31",
                  "schemaVersion": 1
                }
                """);

        assertThatThrownBy(() -> listener.onReservationOutcome(record, acknowledgment))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("key");
        verify(acknowledgment, never()).acknowledge();
    }

    @Test
    void appliesCancelledOutcomeAndAcknowledges() {
        ConsumerRecord<String, String> record = record("""
            {
              "eventId": "cancellation-event-7d14",
              "eventType": "AppointmentCancelled",
              "reservationProcessId": "process-a92b47d0",
              "holdId": "hold-6c0c2f41",
              "requestEventId": "request-event-8a31",
              "reservationId": 8251,
              "status": "CANCELLED",
              "schemaVersion": 1
            }
            """);
        when(store.isEventProcessed("cancellation-event-7d14")).thenReturn(false);

        listener.onReservationOutcome(record, acknowledgment);

        verify(store).apply(
            "cancellation-event-7d14",
            "AppointmentCancelled",
            "process-a92b47d0",
            "hold-6c0c2f41",
            "request-event-8a31",
            ReservationStatus.CANCELLED,
            8251L
        );
        verify(acknowledgment).acknowledge();
    }

    private ConsumerRecord<String, String> record(String payload) {
        return new ConsumerRecord<>(
            "appointment-actions",
            0,
            0,
            "process-a92b47d0",
            payload
        );
    }
}
