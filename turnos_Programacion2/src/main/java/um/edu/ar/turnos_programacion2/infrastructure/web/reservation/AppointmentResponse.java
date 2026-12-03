package um.edu.ar.turnos_programacion2.infrastructure.web.reservation;

import um.edu.ar.turnos_programacion2.domain.reservation.CentralAppointment;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

public record AppointmentResponse(
    Long reservationId,
    String reservationProcessId,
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
    public static AppointmentResponse from(CentralAppointment appointment) {
        return new AppointmentResponse(
            appointment.reservationId(),
            appointment.reservationProcessId(),
            appointment.professionalId(),
            appointment.professionalFirstName(),
            appointment.professionalLastName(),
            appointment.patientFirstName(),
            appointment.patientLastName(),
            appointment.patientPhone(),
            appointment.status(),
            appointment.appointmentDate(),
            appointment.startTime(),
            appointment.endTime(),
            appointment.createdAt(),
            appointment.confirmedAt(),
            appointment.cancelledAt(),
            appointment.cancellationReason()
        );
    }
}
