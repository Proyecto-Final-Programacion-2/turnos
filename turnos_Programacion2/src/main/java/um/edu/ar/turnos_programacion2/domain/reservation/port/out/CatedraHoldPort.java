package um.edu.ar.turnos_programacion2.domain.reservation.port.out;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

public interface CatedraHoldPort {

    HoldCreationResult createHold(
        long professionalId,
        LocalDate date,
        LocalTime startTime,
        String externalPatientId
    );

    InitialConfirmationResult confirmHold(
        String holdId,
        String externalPatientId,
        String patientFirstName,
        String patientLastName
    );

    record HoldCreationResult(
        String holdId,
        String reservationProcessId,
        String status,
        Instant expiresAt
    ) {
    }

    record InitialConfirmationResult(
        String reservationProcessId,
        String status,
        Instant expiresAt
    ) {
    }
}
