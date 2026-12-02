package um.edu.ar.turnos_programacion2.application.availability;

import org.springframework.stereotype.Service;
import um.edu.ar.turnos_programacion2.domain.availability.AppointmentOccupancy;
import um.edu.ar.turnos_programacion2.domain.availability.AvailableSlot;
import um.edu.ar.turnos_programacion2.domain.availability.AvailabilityPorts.OccupancyReadPort;
import um.edu.ar.turnos_programacion2.domain.catalog.CatalogProfessional;
import um.edu.ar.turnos_programacion2.domain.catalog.CatalogServicePort;
import um.edu.ar.turnos_programacion2.domain.catalog.CatalogWeeklySchedule;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class CalculateAvailabilityUseCase {

    private final CatalogServicePort catalogServicePort;
    private final OccupancyReadPort occupancyReadPort;

    public CalculateAvailabilityUseCase(
        CatalogServicePort catalogServicePort,
        OccupancyReadPort occupancyReadPort
    ) {
        this.catalogServicePort = catalogServicePort;
        this.occupancyReadPort = occupancyReadPort;
    }

    public List<AvailableSlot> calculate(
        long professionalId,
        LocalDate from,
        LocalDate to,
        String userAccessToken
    ) {
        if (professionalId < 1) {
            throw new IllegalArgumentException("professionalId must be positive.");
        }
        if (from == null || to == null) {
            throw new IllegalArgumentException("from and to are required.");
        }
        if (to.isBefore(from)) {
            throw new IllegalArgumentException("to must not be before from.");
        }

        CatalogProfessional professional = catalogServicePort
            .findProfessional(professionalId, userAccessToken)
            .orElseThrow(() -> new ProfessionalUnavailableException(
                "PROFESSIONAL_NOT_FOUND",
                "Professional does not exist."
            ));
        if (!professional.enabled()) {
            throw new ProfessionalUnavailableException(
                "PROFESSIONAL_DISABLED",
                "Professional is disabled."
            );
        }

        List<AppointmentOccupancy> occupancies =
            occupancyReadPort.readOccupancies(professionalId, from, to);
        Set<String> unavailableSlots = new HashSet<>();
        for (AppointmentOccupancy occupancy : occupancies) {
            unavailableSlots.add(slotKey(occupancy.date(), occupancy.startTime()));
        }

        List<AvailableSlot> availableSlots = new ArrayList<>();
        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
            for (CatalogWeeklySchedule schedule : professional.schedules()) {
                if (!schedule.enabled()
                    || schedule.dayOfWeek() != date.getDayOfWeek()
                    || schedule.professionalId() != professionalId) {
                    continue;
                }
                LocalTime candidate = schedule.startTime();
                while (!candidate.plusMinutes(schedule.slotDurationMinutes())
                    .isAfter(schedule.endTime())) {
                    if (!unavailableSlots.contains(slotKey(date, candidate))) {
                        availableSlots.add(new AvailableSlot(
                            professionalId,
                            date,
                            candidate,
                            candidate.plusMinutes(schedule.slotDurationMinutes())
                        ));
                    }
                    candidate = candidate.plusMinutes(schedule.slotDurationMinutes());
                }
            }
        }
        return List.copyOf(availableSlots);
    }

    private String slotKey(LocalDate date, LocalTime startTime) {
        return date + "|" + startTime;
    }
}
