package um.edu.ar.turnos_programacion2.application.reservation;

import org.springframework.stereotype.Service;
import um.edu.ar.turnos_programacion2.domain.reservation.model.ReservationProcess;
import um.edu.ar.turnos_programacion2.domain.reservation.model.ReservationStatus;
import um.edu.ar.turnos_programacion2.domain.reservation.port.out.CatedraCancellationPort;
import um.edu.ar.turnos_programacion2.domain.reservation.port.out.ReservationProcessRepository;
import um.edu.ar.turnos_programacion2.domain.reservation.exception.CatedraReservationException;

import java.time.Instant;

@Service
public class CancelOwnReservationUseCase {

    private final ReservationProcessRepository processRepository;
    private final CatedraCancellationPort cancellationPort;

    public CancelOwnReservationUseCase(
        ReservationProcessRepository processRepository,
        CatedraCancellationPort cancellationPort
    ) {
        this.processRepository = processRepository;
        this.cancellationPort = cancellationPort;
    }

    public ReservationProcess cancel(
        long ownerUserId,
        String reservationProcessId,
        String reason
    ) {
        if (ownerUserId < 1) {
            throw new IllegalArgumentException("ownerUserId must be positive.");
        }
        if (reservationProcessId == null || reservationProcessId.isBlank()) {
            throw new IllegalArgumentException("reservationProcessId is required.");
        }
        if (reason != null && reason.length() > 500) {
            throw new IllegalArgumentException("reason must not exceed 500 characters.");
        }

        ReservationProcess process = processRepository
            .findByProcessIdAndOwner(reservationProcessId, ownerUserId)
            .orElseThrow(() -> new CatedraReservationException(
                CatedraReservationException.Kind.PROFESSIONAL_NOT_FOUND,
                "RESERVATION_NOT_FOUND",
                "Reservation process not found."
            ));

        if (process.status() == ReservationStatus.CANCELLED) {
            return process;
        }
        if (process.status() != ReservationStatus.CONFIRMED) {
            throw new CatedraReservationException(
                CatedraReservationException.Kind.INVALID_REQUEST,
                "RESERVATION_NOT_CANCELLABLE",
                "Only confirmed reservations can be cancelled."
            );
        }

        CatedraCancellationPort.CancellationResult result =
            cancellationPort.cancel(reservationProcessId, reason);
        if (!"CANCELLED".equals(result.status())) {
            throw new CatedraReservationException(
                CatedraReservationException.Kind.INVALID_REQUEST,
                "UNEXPECTED_CANCELLATION_STATUS",
                "Catedra did not return a CANCELLED reservation."
            );
        }

        Instant cancelledAt = result.cancelledAt();
        ReservationProcess cancelled = new ReservationProcess(
            process.id(),
            process.ownerUserId(),
            process.externalPatientId(),
            process.holdId(),
            process.reservationProcessId(),
            result.reservationId(),
            process.professionalId(),
            process.appointmentDate(),
            process.startTime(),
            process.endTime(),
            ReservationStatus.CANCELLED,
            process.expiresAt(),
            process.createdAt(),
            cancelledAt,
            process.confirmedAt(),
            cancelledAt
        );
        return processRepository.save(cancelled);
    }
}
