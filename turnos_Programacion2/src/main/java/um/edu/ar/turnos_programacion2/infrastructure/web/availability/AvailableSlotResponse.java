package um.edu.ar.turnos_programacion2.infrastructure.web.availability;

import um.edu.ar.turnos_programacion2.domain.availability.AvailableSlot;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record AvailableSlotResponse(
    Long professionalId,
    LocalDate date,
    LocalTime startTime,
    LocalTime endTime
) {
    public static AvailableSlotResponse from(AvailableSlot slot) {
        return new AvailableSlotResponse(
            slot.professionalId(),
            slot.date(),
            slot.startTime(),
            slot.endTime()
        );
    }

    public static List<AvailableSlotResponse> from(List<AvailableSlot> slots) {
        return slots.stream().map(AvailableSlotResponse::from).toList();
    }
}
