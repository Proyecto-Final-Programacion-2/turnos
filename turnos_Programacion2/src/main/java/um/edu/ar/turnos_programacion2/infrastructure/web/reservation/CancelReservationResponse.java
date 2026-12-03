package um.edu.ar.turnos_programacion2.infrastructure.web.reservation;

import um.edu.ar.turnos_programacion2.domain.reservation.model.ReservationProcess;

import java.time.Instant;

public record CancelReservationResponse(
    Long reservationId,
    String reservationProcessId,
    String status,
    Instant cancelledAt
) {
    public static CancelReservationResponse from(ReservationProcess process) {
        return new CancelReservationResponse(
            process.reservationId(),
            process.reservationProcessId(),
            process.status().name(),
            process.cancelledAt()
        );
    }
}
