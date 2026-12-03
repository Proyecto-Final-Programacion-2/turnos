package um.edu.ar.turnos_programacion2.application.reservation;

import org.springframework.stereotype.Service;
import um.edu.ar.turnos_programacion2.domain.reservation.AdditionalInformationRequestedEvent;

@Service
public class PhoneRequestService {

    private final PhoneRequestStore phoneRequestStore;

    public PhoneRequestService(PhoneRequestStore phoneRequestStore) {
        this.phoneRequestStore = phoneRequestStore;
    }

    public void process(AdditionalInformationRequestedEvent event) {
        if (phoneRequestStore.isEventProcessed(event.eventId())) {
            return;
        }
        phoneRequestStore.process(event);
    }
}
