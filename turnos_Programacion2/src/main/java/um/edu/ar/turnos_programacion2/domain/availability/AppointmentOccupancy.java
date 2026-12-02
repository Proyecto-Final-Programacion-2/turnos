package um.edu.ar.turnos_programacion2.domain.availability;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;

public record AppointmentOccupancy(
    LocalDate date,
    LocalTime startTime,
    OccupancyStatus status,
    Instant expiresAt
) {
    public AppointmentOccupancy {
        Objects.requireNonNull(date, "date is required.");
        Objects.requireNonNull(startTime, "startTime is required.");
        Objects.requireNonNull(status, "status is required.");
        if (status == OccupancyStatus.HELD && expiresAt == null) {
            throw new IllegalArgumentException("expiresAt is required for HELD occupancy.");
        }
        if (status == OccupancyStatus.CONFIRMED && expiresAt != null) {
            throw new IllegalArgumentException("CONFIRMED occupancy cannot have expiresAt.");
        }
    }
}
