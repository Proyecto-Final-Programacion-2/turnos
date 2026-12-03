package um.edu.ar.turnos_programacion2.domain.reservation;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;

public record CentralAppointment(
    Long reservationId,
    String reservationProcessId,
    String externalPatientId,
    Long professionalId,
    String professionalFirstName,
    String professionalLastName,
    String patientFirstName,
    String patientLastName,
    String patientPhone,
    String status,
    LocalDate appointmentDate,
    LocalTime startTime,
    LocalTime endTime,
    Instant createdAt,
    Instant confirmedAt,
    Instant cancelledAt,
    String cancellationReason
) {
    public CentralAppointment {
        Objects.requireNonNull(reservationProcessId, "reservationProcessId is required.");
        Objects.requireNonNull(externalPatientId, "externalPatientId is required.");
        Objects.requireNonNull(status, "status is required.");
        Objects.requireNonNull(appointmentDate, "appointmentDate is required.");
        Objects.requireNonNull(startTime, "startTime is required.");
        Objects.requireNonNull(endTime, "endTime is required.");
    }
}
