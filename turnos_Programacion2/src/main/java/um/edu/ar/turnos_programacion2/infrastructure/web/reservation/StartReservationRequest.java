package um.edu.ar.turnos_programacion2.infrastructure.web.reservation;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

public record StartReservationRequest(
    @Positive(message = "professionalId must be positive")
    @NotNull(message = "professionalId is required")
    Long professionalId,

    @NotNull(message = "date is required")
    LocalDate date,

    @NotNull(message = "startTime is required")
    LocalTime startTime,

    @NotBlank(message = "patientFirstName is required")
    @Size(min = 2, max = 100, message = "patientFirstName must contain between 2 and 100 characters")
    String patientFirstName,

    @NotBlank(message = "patientLastName is required")
    @Size(min = 2, max = 100, message = "patientLastName must contain between 2 and 100 characters")
    String patientLastName
) {
}
