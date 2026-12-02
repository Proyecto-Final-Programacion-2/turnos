package um.edu.ar.turnos_programacion2.domain.availability;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;

public record AvailableSlot(
    Long professionalId,
    LocalDate date,
    LocalTime startTime,
    LocalTime endTime
) {
    public AvailableSlot {
        if (professionalId == null || professionalId < 1) {
            throw new IllegalArgumentException("professionalId must be positive.");
        }
        Objects.requireNonNull(date, "date is required.");
        Objects.requireNonNull(startTime, "startTime is required.");
        Objects.requireNonNull(endTime, "endTime is required.");
        if (!endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("endTime must be after startTime.");
        }
    }
}
