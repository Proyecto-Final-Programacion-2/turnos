package um.edu.ar.turnos_programacion2.application.reservation;

import org.junit.jupiter.api.Test;
import um.edu.ar.turnos_programacion2.application.availability.CalculateAvailabilityUseCase;
import um.edu.ar.turnos_programacion2.domain.availability.AvailableSlot;
import um.edu.ar.turnos_programacion2.domain.reservation.model.ReservationProcess;
import um.edu.ar.turnos_programacion2.domain.reservation.model.ReservationStatus;
import um.edu.ar.turnos_programacion2.domain.reservation.port.out.CatedraHoldPort;
import um.edu.ar.turnos_programacion2.domain.reservation.port.out.ReservationProcessRepository;
import um.edu.ar.turnos_programacion2.domain.user.model.UserAccount;
import um.edu.ar.turnos_programacion2.domain.user.port.out.UserAccountRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StartReservationUseCaseTests {

    @Test
    void persistsHeldThenWaitingForPhoneWithExternalIdentifiers() {
        CalculateAvailabilityUseCase availability = mock(CalculateAvailabilityUseCase.class);
        CatedraHoldPort holdPort = mock(CatedraHoldPort.class);
        ReservationProcessRepository processRepository = mock(ReservationProcessRepository.class);
        UserAccountRepository userRepository = mock(UserAccountRepository.class);

        LocalDate date = LocalDate.of(2026, 12, 7);
        LocalTime start = LocalTime.of(9, 30);
        UserAccount owner = new UserAccount(
            7L,
            "alice",
            "hash",
            "user-42",
            "Alice",
            "Example",
            "alice@example.com",
            true,
            null,
            "es",
            Instant.parse("2026-12-01T12:00:00Z"),
            Set.of("ROLE_USER")
        );
        when(userRepository.findById(7L)).thenReturn(Optional.of(owner));
        when(availability.calculate(15, date, date, "user-token")).thenReturn(List.of(
            new AvailableSlot(15L, date, start, LocalTime.of(10, 0))
        ));
        when(holdPort.createHold(15, date, start, "user-42")).thenReturn(
            new CatedraHoldPort.HoldCreationResult(
                "hold-123",
                "process-123",
                "HELD",
                Instant.parse("2026-12-07T15:00:00Z")
            )
        );
        when(holdPort.confirmHold("hold-123", "user-42", "Juan", "Perez")).thenReturn(
            new CatedraHoldPort.InitialConfirmationResult(
                "process-123",
                "WAITING_FOR_PHONE",
                Instant.parse("2026-12-07T15:00:00Z")
            )
        );
        when(processRepository.save(org.mockito.ArgumentMatchers.any()))
            .thenAnswer(invocation -> {
                ReservationProcess process = invocation.getArgument(0);
                if (process.status() == ReservationStatus.HELD) {
                    return new ReservationProcess(
                        100L,
                        process.ownerUserId(),
                        process.externalPatientId(),
                        process.holdId(),
                        process.reservationProcessId(),
                        process.reservationId(),
                        process.professionalId(),
                        process.appointmentDate(),
                        process.startTime(),
                        process.endTime(),
                        process.status(),
                        process.expiresAt(),
                        process.createdAt(),
                        process.updatedAt(),
                        process.confirmedAt(),
                        process.cancelledAt()
                    );
                }
                return process;
            });

        ReservationProcess result = new StartReservationUseCase(
            availability,
            holdPort,
            processRepository,
            userRepository
        ).start(7, 15, date, start, "Juan", "Perez", "user-token");

        assertThat(result.status()).isEqualTo(ReservationStatus.WAITING_FOR_PHONE);
        assertThat(result.holdId()).isEqualTo("hold-123");
        assertThat(result.reservationProcessId()).isEqualTo("process-123");
        assertThat(result.externalPatientId()).isEqualTo("user-42");
        verify(holdPort).createHold(15, date, start, "user-42");
        verify(holdPort).confirmHold("hold-123", "user-42", "Juan", "Perez");
    }
}
