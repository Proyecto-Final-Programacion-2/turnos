package um.edu.ar.turnos_programacion2.application.availability;

import org.junit.jupiter.api.Test;
import um.edu.ar.turnos_programacion2.domain.availability.AppointmentOccupancy;
import um.edu.ar.turnos_programacion2.domain.availability.AvailableSlot;
import um.edu.ar.turnos_programacion2.domain.availability.AvailabilityPorts.OccupancyReadPort;
import um.edu.ar.turnos_programacion2.domain.availability.OccupancyStatus;
import um.edu.ar.turnos_programacion2.domain.catalog.CatalogProfessional;
import um.edu.ar.turnos_programacion2.domain.catalog.CatalogServicePort;
import um.edu.ar.turnos_programacion2.domain.catalog.CatalogWeeklySchedule;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CalculateAvailabilityUseCaseTests {

    @Test
    void generatesSlotsAndExcludesConfirmedAndHeldStarts() {
        CatalogServicePort catalog = mock(CatalogServicePort.class);
        OccupancyReadPort occupancies = mock(OccupancyReadPort.class);
        LocalDate date = LocalDate.of(2026, 12, 7); // Monday
        CatalogProfessional professional = professional(true, List.of(
            schedule(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(11, 0), 30, true)
        ));
        when(catalog.findProfessional(15, "user-token")).thenReturn(Optional.of(professional));
        when(occupancies.readOccupancies(15, date, date)).thenReturn(List.of(
            new AppointmentOccupancy(date, LocalTime.of(9, 0), OccupancyStatus.CONFIRMED, null),
            new AppointmentOccupancy(date, LocalTime.of(9, 30), OccupancyStatus.HELD,
                java.time.Instant.parse("2026-12-02T20:00:00Z"))
        ));

        List<AvailableSlot> result = new CalculateAvailabilityUseCase(catalog, occupancies)
            .calculate(15, date, date, "user-token");

        assertThat(result).extracting(AvailableSlot::startTime)
            .containsExactly(LocalTime.of(10, 0), LocalTime.of(10, 30));
        verify(catalog).findProfessional(15, "user-token");
        verify(occupancies).readOccupancies(15, date, date);
    }

    @Test
    void returnsEmptyListWhenWeeklyScheduleHasNoMatchingDay() {
        CatalogServicePort catalog = mock(CatalogServicePort.class);
        OccupancyReadPort occupancies = mock(OccupancyReadPort.class);
        LocalDate date = LocalDate.of(2026, 12, 8); // Tuesday
        when(catalog.findProfessional(15, "user-token")).thenReturn(Optional.of(
            professional(true, List.of(
                schedule(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(12, 0), 30, true)
            ))
        ));
        when(occupancies.readOccupancies(15, date, date)).thenReturn(List.of());

        List<AvailableSlot> result = new CalculateAvailabilityUseCase(catalog, occupancies)
            .calculate(15, date, date, "user-token");

        assertThat(result).isEmpty();
    }

    @Test
    void rejectsDisabledProfessionalBeforeReadingOccupancies() {
        CatalogServicePort catalog = mock(CatalogServicePort.class);
        OccupancyReadPort occupancies = mock(OccupancyReadPort.class);
        LocalDate date = LocalDate.of(2026, 12, 7);
        when(catalog.findProfessional(15, "user-token")).thenReturn(Optional.of(
            professional(false, List.of(schedule(
                DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(12, 0), 30, true
            )))
        ));

        assertThatThrownBy(() -> new CalculateAvailabilityUseCase(catalog, occupancies)
            .calculate(15, date, date, "user-token"))
            .isInstanceOf(ProfessionalUnavailableException.class)
            .extracting("code")
            .isEqualTo("PROFESSIONAL_DISABLED");
    }

    @Test
    void validatesRangeAndProfessionalId() {
        CatalogServicePort catalog = mock(CatalogServicePort.class);
        OccupancyReadPort occupancies = mock(OccupancyReadPort.class);
        CalculateAvailabilityUseCase useCase =
            new CalculateAvailabilityUseCase(catalog, occupancies);

        assertThatThrownBy(() -> useCase.calculate(
            0, LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 7), "token"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("professionalId");
        assertThatThrownBy(() -> useCase.calculate(
            15, LocalDate.of(2026, 12, 8), LocalDate.of(2026, 12, 7), "token"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("to");
    }

    private CatalogProfessional professional(boolean enabled, List<CatalogWeeklySchedule> schedules) {
        return new CatalogProfessional(
            15L,
            1L,
            "Clinica",
            "Ana",
            "Gomez",
            enabled,
            schedules
        );
    }

    private CatalogWeeklySchedule schedule(
        DayOfWeek day,
        LocalTime start,
        LocalTime end,
        int duration,
        boolean enabled
    ) {
        return new CatalogWeeklySchedule(
            21L,
            15L,
            day,
            start,
            end,
            duration,
            enabled
        );
    }
}
