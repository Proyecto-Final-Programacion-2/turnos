package um.edu.ar.turnos_programacion2.infrastructure.web.reservation;

import jakarta.validation.constraints.NotBlank;

public record SubmitPhoneRequest(
    @NotBlank(message = "phoneNumber is required")
    String phoneNumber
) {
}
