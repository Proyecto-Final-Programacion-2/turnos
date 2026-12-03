package um.edu.ar.turnos_programacion2.infrastructure.persistence.reservation;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import um.edu.ar.turnos_programacion2.application.reservation.PhoneRequestStore;
import um.edu.ar.turnos_programacion2.domain.reservation.AdditionalInformationRequestedEvent;

@Component
public class JpaPhoneRequestStore implements PhoneRequestStore {

    private final SpringDataProcessedTurnosEventRepository processedEventRepository;
    private final SpringDataReservationProcessRepository reservationProcessRepository;

    public JpaPhoneRequestStore(
        SpringDataProcessedTurnosEventRepository processedEventRepository,
        SpringDataReservationProcessRepository reservationProcessRepository
    ) {
        this.processedEventRepository = processedEventRepository;
        this.reservationProcessRepository = reservationProcessRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isEventProcessed(String eventId) {
        return processedEventRepository.existsById(eventId);
    }

    @Override
    @Transactional
    public void process(AdditionalInformationRequestedEvent event) {
        if (processedEventRepository.existsById(event.eventId())) {
            return;
        }
        ReservationProcessJpaEntity process = reservationProcessRepository
            .findByReservationProcessId(event.reservationProcessId())
            .orElseThrow(() -> new IllegalArgumentException(
                "Reservation process not found for AdditionalInformationRequested."
            ));
        if (!process.holdIdValue().equals(event.holdId())
            || !process.expiresAtValue().equals(event.expiresAt())
            || process.expiresAtValue().isBefore(event.occurredAt())) {
            throw new IllegalArgumentException(
                "AdditionalInformationRequested does not match the local process."
            );
        }
        process.associatePhoneRequest(event.eventId());
        processedEventRepository.saveAndFlush(new ProcessedTurnosEventJpaEntity(
            event.eventId(),
            event.reservationProcessId(),
            event.eventType()
        ));
    }
}
