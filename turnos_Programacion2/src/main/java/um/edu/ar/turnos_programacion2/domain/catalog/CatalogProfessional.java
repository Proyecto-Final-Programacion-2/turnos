package um.edu.ar.turnos_programacion2.domain.catalog;

import java.util.List;
import java.util.Objects;

public record CatalogProfessional(
    Long id,
    Long categoryId,
    String categoryName,
    String firstName,
    String lastName,
    boolean enabled,
    List<CatalogWeeklySchedule> schedules
) {
    public CatalogProfessional {
        if (id == null || id < 1) {
            throw new IllegalArgumentException("Professional id must be positive.");
        }
        if (categoryId == null || categoryId < 1) {
            throw new IllegalArgumentException("Category id must be positive.");
        }
        requireText(firstName, "firstName");
        requireText(lastName, "lastName");
        schedules = List.copyOf(Objects.requireNonNull(schedules, "schedules is required"));
    }

    private static void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required.");
        }
    }
}
