package um.edu.ar.turnos_programacion2.application.reservation;

import org.springframework.stereotype.Service;
import um.edu.ar.turnos_programacion2.domain.reservation.AdditionalInformationSubmittedEvent;
import um.edu.ar.turnos_programacion2.infrastructure.persistence.reservation.SpringDataReservationProcessRepository;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
public class SubmitPhoneUseCase {

    private final PhoneNumberNormalizer normalizer;
    private final PhoneSubmissionPort phoneSubmissionPort;
    private final SpringDataReservationProcessRepository processRepository;

    public SubmitPhoneUseCase(
        PhoneNumberNormalizer normalizer,
        PhoneSubmissionPort phoneSubmissionPort,
        SpringDataReservationProcessRepository processRepository
    ) {
        this.normalizer = normalizer;
        this.phoneSubmissionPort = phoneSubmissionPort;
        this.processRepository = processRepository;
    }

    public void submit(
        String groupId,
        long ownerUserId,
        String reservationProcessId,
        String phoneNumber
    ) {
        var process = processRepository.findByReservationProcessIdAndOwner_Id(
            reservationProcessId,
            ownerUserId
        )
            .orElseThrow(() -> new IllegalArgumentException("Reservation process not found."));
        if (process.getRequestEventId() == null || process.getRequestEventId().isBlank()) {
            throw new IllegalStateException("The process has no pending phone request.");
        }
        if (process.getExpiresAt().isBefore(Instant.now())) {
            throw new IllegalStateException("The phone submission window has expired.");
        }
        String normalizedPhone = normalizer.normalize(phoneNumber);
        AdditionalInformationSubmittedEvent event =
            new AdditionalInformationSubmittedEvent(
                "phone-submitted-" + UUID.randomUUID(),
                "AdditionalInformationSubmitted",
                groupId,
                reservationProcessId,
                process.getHoldId(),
                process.getRequestEventId(),
                Map.of("phoneNumber", normalizedPhone),
                Instant.now(),
                1
            );
        phoneSubmissionPort.publish(event);
    }
}
