package um.edu.ar.turnos_programacion2.application.reservation;

import org.junit.jupiter.api.Test;
import um.edu.ar.turnos_programacion2.domain.reservation.AppointmentPage;
import um.edu.ar.turnos_programacion2.domain.reservation.CentralAppointment;
import um.edu.ar.turnos_programacion2.domain.reservation.port.out.CatedraAppointmentPort;
import um.edu.ar.turnos_programacion2.domain.user.model.UserAccount;
import um.edu.ar.turnos_programacion2.domain.user.port.out.UserAccountRepository;
import um.edu.ar.turnos_programacion2.infrastructure.persistence.reservation.ReservationProcessJpaEntity;
import um.edu.ar.turnos_programacion2.infrastructure.persistence.reservation.SpringDataReservationProcessRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ListOwnReservationsUseCaseTests {

    @Test
    void returnsOnlyCentralAppointmentsAssociatedWithOwnerProcess() {
        CatedraAppointmentPort central = mock(CatedraAppointmentPort.class);
        UserAccountRepository users = mock(UserAccountRepository.class);
        SpringDataReservationProcessRepository processes =
            mock(SpringDataReservationProcessRepository.class);
        UserAccount owner = new UserAccount(
            7L, "alice", "hash", "user-42", "Alice", "Example",
            "alice@example.com", true, null, "es",
            Instant.parse("2026-12-01T12:00:00Z"), Set.of("ROLE_USER")
        );
        when(users.findById(7L)).thenReturn(Optional.of(owner));

        CentralAppointment owned = appointment("process-owned", "user-42");
        CentralAppointment foreign = appointment("process-foreign", "user-42");
        when(central.listAppointments("user-42", null, null, null, 0, 20))
            .thenReturn(new AppointmentPage(List.of(owned, foreign), 0, 20, 2, 1));

        ReservationProcessJpaEntity ownedProcess = mock(ReservationProcessJpaEntity.class);
        when(ownedProcess.ownerIdValue()).thenReturn(7L);
        when(ownedProcess.reservationProcessIdValue()).thenReturn("process-owned");
        when(processes.findAll()).thenReturn(List.of(ownedProcess));

        var result = new ListOwnReservationsUseCase(central, users, processes)
            .list(7, null, null, null, 0, 20);

        assertThat(result.content()).extracting(CentralAppointment::reservationProcessId)
            .containsExactly("process-owned");
    }

    @Test
    void rejectsInvalidStatusDateRangeAndPagination() {
        CatedraAppointmentPort central = mock(CatedraAppointmentPort.class);
        UserAccountRepository users = mock(UserAccountRepository.class);
        SpringDataReservationProcessRepository processes =
            mock(SpringDataReservationProcessRepository.class);
        var useCase = new ListOwnReservationsUseCase(central, users, processes);

        assertThatThrownBy(() -> useCase.list(
            7, "INVALID", null, null, 0, 20))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("status");
        assertThatThrownBy(() -> useCase.list(
            7, null,
            LocalDate.of(2026, 12, 8),
            LocalDate.of(2026, 12, 7),
            0, 20))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("to");
        assertThatThrownBy(() -> useCase.list(7, null, null, null, 0, 101))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("size");
    }

    private CentralAppointment appointment(String processId, String externalPatientId) {
        return new CentralAppointment(
            8251L,
            processId,
            externalPatientId,
            15L,
            "Ana",
            "Gomez",
            "Juan",
            "Perez",
            "+5492615551234",
            "CONFIRMED",
            LocalDate.of(2026, 12, 7),
            LocalTime.of(9, 30),
            LocalTime.of(10, 0),
            Instant.parse("2026-12-07T12:00:00Z"),
            Instant.parse("2026-12-07T12:05:00Z"),
            null,
            null
        );
    }
}
