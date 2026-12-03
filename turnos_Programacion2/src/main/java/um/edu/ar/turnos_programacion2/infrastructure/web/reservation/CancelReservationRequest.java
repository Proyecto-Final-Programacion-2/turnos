package um.edu.ar.turnos_programacion2.infrastructure.web.reservation;

import jakarta.validation.constraints.Size;

public record CancelReservationRequest(
    @Size(max = 500, message = "reason must not exceed 500 characters")
    String reason
) {
}
