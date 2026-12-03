package um.edu.ar.turnos_programacion2.infrastructure.web.reservation;

import um.edu.ar.turnos_programacion2.domain.reservation.AppointmentPage;

import java.util.List;

public record OwnAppointmentsResponse(
    List<AppointmentResponse> content,
    int page,
    int size,
    long totalElements,
    int totalPages
) {
    public static OwnAppointmentsResponse from(AppointmentPage page) {
        return new OwnAppointmentsResponse(
            page.content().stream().map(AppointmentResponse::from).toList(),
            page.page(),
            page.size(),
            page.totalElements(),
            page.totalPages()
        );
    }
}
