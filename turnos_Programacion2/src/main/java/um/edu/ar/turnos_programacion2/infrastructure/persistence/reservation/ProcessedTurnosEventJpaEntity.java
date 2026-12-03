package um.edu.ar.turnos_programacion2.infrastructure.persistence.reservation;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "processed_turnos_event")
public class ProcessedTurnosEventJpaEntity {

    @Id
    @Column(name = "event_id", length = 200)
    private String eventId;

    @Column(name = "reservation_process_id", nullable = false, length = 255)
    private String reservationProcessId;

    @Column(name = "event_type", nullable = false, length = 100)
    private String eventType;

    @Column(name = "processed_at", nullable = false)
    private Instant processedAt;

    protected ProcessedTurnosEventJpaEntity() {
    }

    ProcessedTurnosEventJpaEntity(
        String eventId,
        String reservationProcessId,
        String eventType
    ) {
        this.eventId = eventId;
        this.reservationProcessId = reservationProcessId;
        this.eventType = eventType;
        this.processedAt = Instant.now();
    }
}
