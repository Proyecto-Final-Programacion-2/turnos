package um.edu.ar.turnos_programacion2.application.reservation;

import um.edu.ar.turnos_programacion2.domain.reservation.AdditionalInformationSubmittedEvent;

public interface PhoneSubmissionPort {

    void publish(AdditionalInformationSubmittedEvent event);
}
