package um.edu.ar.turnos_programacion2.domain.catalog;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Objects;

public record CatalogWeeklySchedule(
    Long id,
    Long professionalId,
    DayOfWeek dayOfWeek,
    LocalTime startTime,
    LocalTime endTime,
    int slotDurationMinutes,
    boolean enabled
) {
    public CatalogWeeklySchedule {
        if (id == null || id < 1) {
            throw new IllegalArgumentException("Schedule id must be positive.");
        }
        if (professionalId == null || professionalId < 1) {
            throw new IllegalArgumentException("Professional id must be positive.");
        }
        Objects.requireNonNull(dayOfWeek, "dayOfWeek is required.");
        Objects.requireNonNull(startTime, "startTime is required.");
        Objects.requireNonNull(endTime, "endTime is required.");
        if (!endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("endTime must be after startTime.");
        }
        if (slotDurationMinutes < 1) {
            throw new IllegalArgumentException("slotDurationMinutes must be positive.");
        }
    }
}
