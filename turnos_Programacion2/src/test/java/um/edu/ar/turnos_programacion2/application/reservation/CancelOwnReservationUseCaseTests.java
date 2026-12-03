package um.edu.ar.turnos_programacion2.application.reservation;

import org.junit.jupiter.api.Test;
import um.edu.ar.turnos_programacion2.domain.reservation.exception.CatedraReservationException;
import um.edu.ar.turnos_programacion2.domain.reservation.model.ReservationProcess;
import um.edu.ar.turnos_programacion2.domain.reservation.model.ReservationStatus;
import um.edu.ar.turnos_programacion2.domain.reservation.port.out.CatedraCancellationPort;
import um.edu.ar.turnos_programacion2.domain.reservation.port.out.ReservationProcessRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CancelOwnReservationUseCaseTests {

    @Test
    void cancelsOwnedConfirmedReservationAndPersistsCancellation() {
        ReservationProcessRepository processes = mock(ReservationProcessRepository.class);
        CatedraCancellationPort central = mock(CatedraCancellationPort.class);
        ReservationProcess confirmed = reservation(ReservationStatus.CONFIRMED);
        when(processes.findByProcessIdAndOwner("process-a92b47d0", 7L))
            .thenReturn(Optional.of(confirmed));
        when(central.cancel("process-a92b47d0", "Cambio"))
            .thenReturn(new CatedraCancellationPort.CancellationResult(
                8251L,
                "process-a92b47d0",
                "CANCELLED",
                Instant.parse("2026-12-03T12:00:00Z")
            ));
        when(processes.save(org.mockito.ArgumentMatchers.any()))
            .thenAnswer(invocation -> invocation.getArgument(0));

        ReservationProcess result = new CancelOwnReservationUseCase(processes, central)
            .cancel(7, "process-a92b47d0", "Cambio");

        assertThat(result.status()).isEqualTo(ReservationStatus.CANCELLED);
        assertThat(result.reservationId()).isEqualTo(8251L);
        assertThat(result.cancelledAt()).isNotNull();
        verify(central).cancel("process-a92b47d0", "Cambio");
    }

    @Test
    void alreadyCancelledReservationIsIdempotentWithoutCentralCall() {
        ReservationProcessRepository processes = mock(ReservationProcessRepository.class);
        CatedraCancellationPort central = mock(CatedraCancellationPort.class);
        ReservationProcess cancelled = reservation(ReservationStatus.CANCELLED);
        when(processes.findByProcessIdAndOwner("process-a92b47d0", 7L))
            .thenReturn(Optional.of(cancelled));

        ReservationProcess result = new CancelOwnReservationUseCase(processes, central)
            .cancel(7, "process-a92b47d0", null);

        assertThat(result).isSameAs(cancelled);
        verify(central, never()).cancel(
            org.mockito.ArgumentMatchers.any(),
            org.mockito.ArgumentMatchers.any()
        );
    }

    @Test
    void rejectsMissingOwnerAndNonCancellableState() {
        ReservationProcessRepository processes = mock(ReservationProcessRepository.class);
        CatedraCancellationPort central = mock(CatedraCancellationPort.class);
        CancelOwnReservationUseCase useCase =
            new CancelOwnReservationUseCase(processes, central);

        assertThatThrownBy(() -> useCase.cancel(
            7, "missing", null))
            .isInstanceOf(CatedraReservationException.class)
            .extracting("code")
            .isEqualTo("RESERVATION_NOT_FOUND");

        when(processes.findByProcessIdAndOwner("process-held", 7L))
            .thenReturn(Optional.of(reservation(ReservationStatus.HELD)));
        assertThatThrownBy(() -> useCase.cancel(
            7, "process-held", null))
            .isInstanceOf(CatedraReservationException.class)
            .extracting("code")
            .isEqualTo("RESERVATION_NOT_CANCELLABLE");
    }

    private ReservationProcess reservation(ReservationStatus status) {
        Instant now = Instant.parse("2026-12-03T11:00:00Z");
        return new ReservationProcess(
            100L,
            7L,
            "user-42",
            "hold-123",
            "process-a92b47d0",
            8251L,
            15L,
            LocalDate.of(2026, 12, 7),
            LocalTime.of(9, 30),
            LocalTime.of(10, 0),
            status,
            Instant.parse("2026-12-07T15:00:00Z"),
            now,
            now,
            status == ReservationStatus.CONFIRMED ? now : null,
            status == ReservationStatus.CANCELLED ? now : null
        );
    }
}
