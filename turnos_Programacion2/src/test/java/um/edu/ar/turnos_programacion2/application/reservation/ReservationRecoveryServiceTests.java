package um.edu.ar.turnos_programacion2.application.reservation;

import org.junit.jupiter.api.Test;
import um.edu.ar.turnos_programacion2.domain.reservation.AppointmentPage;
import um.edu.ar.turnos_programacion2.domain.reservation.CentralAppointment;
import um.edu.ar.turnos_programacion2.domain.reservation.model.ReservationStatus;
import um.edu.ar.turnos_programacion2.domain.reservation.port.out.CatedraAppointmentPort;
import um.edu.ar.turnos_programacion2.infrastructure.persistence.reservation.ReservationProcessJpaEntity;
import um.edu.ar.turnos_programacion2.infrastructure.persistence.reservation.SpringDataReservationProcessRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReservationRecoveryServiceTests {

    @Test
    void expiresPendingProcessPastExternalDeadlineWithoutReconciliation() {
        SpringDataReservationProcessRepository repository =
            mock(SpringDataReservationProcessRepository.class);
        CatedraAppointmentPort central = mock(CatedraAppointmentPort.class);
        ReservationProcessJpaEntity process = mock(ReservationProcessJpaEntity.class);
        when(process.getExpiresAt()).thenReturn(Instant.now().minusSeconds(60));
        when(repository.findByStatusIn(List.of(
            ReservationStatus.HELD,
            ReservationStatus.WAITING_FOR_PHONE,
            ReservationStatus.PHONE_REJECTED
        ))).thenReturn(List.of(process));

        new ReservationRecoveryService(repository, central).recoverPendingProcesses();

        verify(process).reconcileStatus(ReservationStatus.EXPIRED);
        verify(central, never()).listAppointments(
            org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.anyInt(),
            org.mockito.ArgumentMatchers.anyInt()
        );
    }

    @Test
    void reconcilesConfirmedProcessAndPersistsReservationId() {
        SpringDataReservationProcessRepository repository =
            mock(SpringDataReservationProcessRepository.class);
        CatedraAppointmentPort central = mock(CatedraAppointmentPort.class);
        ReservationProcessJpaEntity process = mock(ReservationProcessJpaEntity.class);
        when(process.getExpiresAt()).thenReturn(Instant.now().plusSeconds(3600));
        when(process.getRecoveryAttempts()).thenReturn(0);
        when(process.getExternalPatientId()).thenReturn("user-42");
        when(process.getAppointmentDate()).thenReturn(LocalDate.of(2026, 12, 7));
        when(process.reservationProcessIdValue()).thenReturn("process-a92b47d0");
        when(repository.findByStatusIn(org.mockito.ArgumentMatchers.anyList()))
            .thenReturn(List.of(process));
        when(central.listAppointments(
            "user-42", null,
            LocalDate.of(2026, 12, 7),
            LocalDate.of(2026, 12, 7),
            0, 100
        )).thenReturn(new AppointmentPage(
            List.of(centralConfirmed()),
            0,
            100,
            1,
            1
        ));

        new ReservationRecoveryService(repository, central).recoverPendingProcesses();

        verify(process).setReservationId(8251L);
        verify(process).reconcileStatus(ReservationStatus.CONFIRMED);
    }

    @Test
    void stopsReconcilingAfterMaximumAttempts() {
        SpringDataReservationProcessRepository repository =
            mock(SpringDataReservationProcessRepository.class);
        CatedraAppointmentPort central = mock(CatedraAppointmentPort.class);
        ReservationProcessJpaEntity process = mock(ReservationProcessJpaEntity.class);
        when(process.getExpiresAt()).thenReturn(Instant.now().plusSeconds(3600));
        when(process.getRecoveryAttempts())
            .thenReturn(ReservationRecoveryService.MAX_RECOVERY_ATTEMPTS);
        when(repository.findByStatusIn(org.mockito.ArgumentMatchers.anyList()))
            .thenReturn(List.of(process));

        new ReservationRecoveryService(repository, central).recoverPendingProcesses();

        verify(central, never()).listAppointments(
            org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.anyInt(),
            org.mockito.ArgumentMatchers.anyInt()
        );
    }

    private CentralAppointment centralConfirmed() {
        return new CentralAppointment(
            8251L,
            "process-a92b47d0",
            "user-42",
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
