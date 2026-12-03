package um.edu.ar.turnos_programacion2.application.reservation;

import org.junit.jupiter.api.Test;
import um.edu.ar.turnos_programacion2.domain.reservation.AdditionalInformationRequestedEvent;
import static org.mockito.Mockito.doThrow;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PhoneRequestServiceTests {

    @Test
    void ignoresDuplicateEvent() {
        PhoneRequestStore store = mock(PhoneRequestStore.class);
        AdditionalInformationRequestedEvent event = event();
        when(store.isEventProcessed(event.eventId())).thenReturn(true);

        new PhoneRequestService(store).process(event);

        verify(store, never()).process(event);
    }

    @Test
    void processesNewEventOnce() {
        PhoneRequestStore store = mock(PhoneRequestStore.class);
        AdditionalInformationRequestedEvent event = event();
        when(store.isEventProcessed(event.eventId())).thenReturn(false);

        new PhoneRequestService(store).process(event);

        verify(store).process(event);
    }

    @Test
    void listenerStyleFailureDoesNotMarkDuplicateBeforeStoreSucceeds() {
        PhoneRequestStore store = mock(PhoneRequestStore.class);
        AdditionalInformationRequestedEvent event = event();
        when(store.isEventProcessed(event.eventId())).thenReturn(false);
        doThrow(new IllegalStateException("persistence failed"))
            .when(store)
            .process(event);

        assertThatThrownBy(() -> new PhoneRequestService(store).process(event))
            .isInstanceOf(IllegalStateException.class)
            .hasMessage("persistence failed");
        verify(store).process(event);
    }

    private AdditionalInformationRequestedEvent event() {
        return new AdditionalInformationRequestedEvent(
            "request-event-8a31",
            "AdditionalInformationRequested",
            "process-a92b47d0",
            "hold-6c0c2f41",
            "PHONE_NUMBER",
            "Ingrese un numero",
            Instant.parse("2026-09-10T14:44:50Z"),
            Instant.parse("2026-09-10T14:35:10Z"),
            1
        );
    }
}
