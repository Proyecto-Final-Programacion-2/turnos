package um.edu.ar.turnos_programacion2.domain.reservation.port.out;

import um.edu.ar.turnos_programacion2.domain.reservation.AppointmentPage;

import java.time.LocalDate;

public interface CatedraAppointmentPort {

    AppointmentPage listAppointments(
        String externalPatientId,
        String status,
        LocalDate from,
        LocalDate to,
        int page,
        int size
    );
}
