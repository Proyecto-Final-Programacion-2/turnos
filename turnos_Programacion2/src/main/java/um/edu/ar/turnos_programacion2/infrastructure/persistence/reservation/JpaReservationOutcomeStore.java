package um.edu.ar.turnos_programacion2.infrastructure.persistence.reservation;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import um.edu.ar.turnos_programacion2.application.reservation.ReservationOutcomeStore;
import um.edu.ar.turnos_programacion2.domain.reservation.model.ReservationStatus;

@Component
public class JpaReservationOutcomeStore implements ReservationOutcomeStore {

    private final SpringDataProcessedTurnosEventRepository processedEventRepository;
    private final SpringDataReservationProcessRepository processRepository;

    public JpaReservationOutcomeStore(
        SpringDataProcessedTurnosEventRepository processedEventRepository,
        SpringDataReservationProcessRepository processRepository
    ) {
        this.processedEventRepository = processedEventRepository;
        this.processRepository = processRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isEventProcessed(String eventId) {
        return processedEventRepository.existsById(eventId);
    }

    @Override
    @Transactional
    public void apply(
        String eventId,
        String eventType,
        String reservationProcessId,
        String holdId,
        String requestEventId,
        ReservationStatus status,
        Long reservationId
    ) {
        if (processedEventRepository.existsById(eventId)) {
            return;
        }
        ReservationProcessJpaEntity process = processRepository
            .findByReservationProcessId(reservationProcessId)
            .orElseThrow(() -> new IllegalArgumentException("Reservation process not found."));
        if (!process.holdIdValue().equals(holdId)
            || process.getRequestEventId() == null
            || !process.getRequestEventId().equals(requestEventId)) {
            throw new IllegalArgumentException("Reservation outcome does not match the local process.");
        }
        process.reconcileStatus(status);
        if (reservationId != null) {
            process.setReservationId(reservationId);
        }
        processedEventRepository.saveAndFlush(new ProcessedTurnosEventJpaEntity(
            eventId,
            reservationProcessId,
            eventType
        ));
    }
}
