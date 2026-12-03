package um.edu.ar.turnos_programacion2.application.reservation;

import org.springframework.stereotype.Service;
import um.edu.ar.turnos_programacion2.application.availability.CalculateAvailabilityUseCase;
import um.edu.ar.turnos_programacion2.application.availability.ProfessionalUnavailableException;
import um.edu.ar.turnos_programacion2.domain.availability.AvailableSlot;
import um.edu.ar.turnos_programacion2.domain.reservation.exception.CatedraReservationException;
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
import java.util.Objects;

@Service
public class StartReservationUseCase {

    private final CalculateAvailabilityUseCase calculateAvailability;
    private final CatedraHoldPort catedraHoldPort;
    private final ReservationProcessRepository reservationProcessRepository;
    private final UserAccountRepository userAccountRepository;

    public StartReservationUseCase(
        CalculateAvailabilityUseCase calculateAvailability,
        CatedraHoldPort catedraHoldPort,
        ReservationProcessRepository reservationProcessRepository,
        UserAccountRepository userAccountRepository
    ) {
        this.calculateAvailability = calculateAvailability;
        this.catedraHoldPort = catedraHoldPort;
        this.reservationProcessRepository = reservationProcessRepository;
        this.userAccountRepository = userAccountRepository;
    }

    public ReservationProcess start(
        long ownerUserId,
        long professionalId,
        LocalDate date,
        LocalTime startTime,
        String patientFirstName,
        String patientLastName,
        String userAccessToken
    ) {
        if (ownerUserId < 1) {
            throw new IllegalArgumentException("ownerUserId must be positive.");
        }
        validateName(patientFirstName, "patientFirstName");
        validateName(patientLastName, "patientLastName");

        UserAccount owner = userAccountRepository.findById(ownerUserId)
            .orElseThrow(() -> new IllegalArgumentException("Authenticated user does not exist."));

        List<AvailableSlot> slots = calculateAvailability.calculate(
            professionalId,
            date,
            date,
            userAccessToken
        );
        AvailableSlot selected = slots.stream()
            .filter(slot -> slot.date().equals(date) && slot.startTime().equals(startTime))
            .findFirst()
            .orElseThrow(() -> new CatedraReservationException(
                CatedraReservationException.Kind.INVALID_SLOT,
                "INVALID_SLOT",
                "The requested slot is outside the enabled and available schedule."
            ));

        CatedraHoldPort.HoldCreationResult hold = catedraHoldPort.createHold(
            professionalId,
            date,
            startTime,
            owner.externalPatientId()
        );
        if (!"HELD".equals(hold.status())) {
            throw new CatedraReservationException(
                CatedraReservationException.Kind.INVALID_REQUEST,
                "UNEXPECTED_HOLD_STATUS",
                "Catedra did not return a HELD hold."
            );
        }

        Instant now = Instant.now();
        ReservationProcess heldProcess = new ReservationProcess(
            null,
            owner.id(),
            owner.externalPatientId(),
            hold.holdId(),
            hold.reservationProcessId(),
            null,
            professionalId,
            date,
            selected.startTime(),
            selected.endTime(),
            ReservationStatus.HELD,
            hold.expiresAt(),
            now,
            now,
            null,
            null
        );
        ReservationProcess persisted = reservationProcessRepository.save(heldProcess);

        CatedraHoldPort.InitialConfirmationResult confirmation =
            catedraHoldPort.confirmHold(
                hold.holdId(),
                owner.externalPatientId(),
                patientFirstName,
                patientLastName
            );
        if (!"WAITING_FOR_PHONE".equals(confirmation.status())) {
            throw new CatedraReservationException(
                CatedraReservationException.Kind.INVALID_REQUEST,
                "UNEXPECTED_CONFIRMATION_STATUS",
                "Catedra did not return WAITING_FOR_PHONE."
            );
        }

        Instant updatedAt = Instant.now();
        ReservationProcess waiting = new ReservationProcess(
            persisted.id(),
            persisted.ownerUserId(),
            persisted.externalPatientId(),
            persisted.holdId(),
            confirmation.reservationProcessId(),
            persisted.reservationId(),
            persisted.professionalId(),
            persisted.appointmentDate(),
            persisted.startTime(),
            persisted.endTime(),
            ReservationStatus.WAITING_FOR_PHONE,
            confirmation.expiresAt(),
            persisted.createdAt(),
            updatedAt,
            updatedAt,
            null
        );
        return reservationProcessRepository.save(waiting);
    }

    private void validateName(String value, String field) {
        if (value == null || value.isBlank()
            || value.trim().length() < 2
            || value.trim().length() > 100) {
            throw new IllegalArgumentException(field + " must contain between 2 and 100 characters.");
        }
    }
}
