package um.edu.ar.turnos_programacion2.domain.reservation.port.out;

import java.time.Instant;

public interface CatedraCancellationPort {

    CancellationResult cancel(String reservationProcessId, String reason);

    record CancellationResult(
        Long reservationId,
        String reservationProcessId,
        String status,
        Instant cancelledAt
    ) {
    }
}
