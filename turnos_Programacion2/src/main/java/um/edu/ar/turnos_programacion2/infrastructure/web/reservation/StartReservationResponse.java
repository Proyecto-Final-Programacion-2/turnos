package um.edu.ar.turnos_programacion2.infrastructure.web.reservation;

import um.edu.ar.turnos_programacion2.domain.reservation.model.ReservationProcess;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

public record StartReservationResponse(
    Long id,
    String holdId,
    String reservationProcessId,
    Long professionalId,
    LocalDate appointmentDate,
    LocalTime startTime,
    LocalTime endTime,
    String status,
    Instant expiresAt
) {
    public static StartReservationResponse from(ReservationProcess process) {
        return new StartReservationResponse(
            process.id(),
            process.holdId(),
            process.reservationProcessId(),
            process.professionalId(),
            process.appointmentDate(),
            process.startTime(),
            process.endTime(),
            process.status().name(),
            process.expiresAt()
        );
    }
}
