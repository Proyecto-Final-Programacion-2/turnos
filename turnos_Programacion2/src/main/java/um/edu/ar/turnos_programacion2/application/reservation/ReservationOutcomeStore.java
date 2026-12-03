package um.edu.ar.turnos_programacion2.application.reservation;

import um.edu.ar.turnos_programacion2.domain.reservation.model.ReservationStatus;

public interface ReservationOutcomeStore {

    boolean isEventProcessed(String eventId);

    void apply(
        String eventId,
        String eventType,
        String reservationProcessId,
        String holdId,
        String requestEventId,
        ReservationStatus status,
        Long reservationId
    );
}
