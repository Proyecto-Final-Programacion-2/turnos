package um.edu.ar.turnos_programacion2.application.reservation;

import um.edu.ar.turnos_programacion2.domain.reservation.AdditionalInformationRequestedEvent;

public interface PhoneRequestStore {

    boolean isEventProcessed(String eventId);

    void process(AdditionalInformationRequestedEvent event);
}
