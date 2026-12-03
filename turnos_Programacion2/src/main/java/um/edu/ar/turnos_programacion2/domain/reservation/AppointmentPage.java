package um.edu.ar.turnos_programacion2.domain.reservation;

import java.util.List;

public record AppointmentPage(
    List<CentralAppointment> content,
    int page,
    int size,
    long totalElements,
    int totalPages
) {
    public AppointmentPage {
        content = List.copyOf(content);
    }
}
