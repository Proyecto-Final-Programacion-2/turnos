package um.edu.ar.turnos_programacion2.domain.availability;

import java.time.LocalDate;
import java.util.List;

public interface AvailabilityPorts {
    interface OccupancyReadPort {
        List<AppointmentOccupancy> readOccupancies(
            long professionalId,
            LocalDate from,
            LocalDate to
        );
    }
}
