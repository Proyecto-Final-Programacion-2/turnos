package um.edu.ar.turnos_programacion2.infrastructure.persistence.reservation;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import um.edu.ar.turnos_programacion2.domain.reservation.model.ReservationProcess;
import um.edu.ar.turnos_programacion2.domain.reservation.model.ReservationStatus;
import um.edu.ar.turnos_programacion2.infrastructure.persistence.user.UserAccountJpaEntity;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

// Representacion ORM separada del modelo de dominio para mantener JPA en infraestructura.
@Entity
@Table(
    name = "reservation_process",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_reservation_process_hold_id", columnNames = "hold_id"),
        @UniqueConstraint(name = "uk_reservation_process_external_id", columnNames = "reservation_process_id"),
        @UniqueConstraint(name = "uk_reservation_process_reservation_id", columnNames = "reservation_id")
    }
)
public class ReservationProcessJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_user_id", nullable = false)
    private UserAccountJpaEntity owner;

    @Column(name = "external_patient_id", nullable = false, length = 100)
    private String externalPatientId;

    @Column(name = "hold_id", nullable = false, length = 255)
    private String holdId;

    @Column(name = "reservation_process_id", nullable = false, length = 255)
    private String reservationProcessId;

    @Column(name = "reservation_id")
    private Long reservationId;

    @Column(name = "professional_id", nullable = false)
    private Long professionalId;

    @Column(name = "appointment_date", nullable = false)
    private LocalDate appointmentDate;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ReservationStatus status;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "confirmed_at")
    private Instant confirmedAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Column(name = "request_event_id", length = 200)
    private String requestEventId;

    @Column(name = "recovery_attempts", nullable = false)
    private int recoveryAttempts;

    @Column(name = "reconciled_at")
    private Instant reconciledAt;

    protected ReservationProcessJpaEntity() {
    }

    void associatePhoneRequest(String eventId) {
        this.requestEventId = eventId;
        this.updatedAt = java.time.Instant.now();
    }

    String holdIdValue() {
        return holdId;
    }

    java.time.Instant expiresAtValue() {
        return expiresAt;
    }

    public String getRequestEventId() {
        return requestEventId;
    }

    public String getHoldId() {
        return holdId;
    }

    public java.time.Instant getExpiresAt() {
        return expiresAt;
    }

    public Long ownerIdValue() {
        return owner.getId();
    }

    public String reservationProcessIdValue() {
        return reservationProcessId;
    }

    public String getExternalPatientId() {
        return externalPatientId;
    }

    public java.time.LocalDate getAppointmentDate() {
        return appointmentDate;
    }

    void applyOutcome(um.edu.ar.turnos_programacion2.domain.reservation.model.ReservationStatus status) {
        this.status = status;
        this.updatedAt = java.time.Instant.now();
        if (status == um.edu.ar.turnos_programacion2.domain.reservation.model.ReservationStatus.CONFIRMED) {
            this.confirmedAt = java.time.Instant.now();
        }
        if (status == um.edu.ar.turnos_programacion2.domain.reservation.model.ReservationStatus.CANCELLED) {
            this.cancelledAt = java.time.Instant.now();
        }
    }

    public void setReservationId(Long reservationId) {
        this.reservationId = reservationId;
    }

    public int getRecoveryAttempts() {
        return recoveryAttempts;
    }

    public void incrementRecoveryAttempt(Instant reconciledAt) {
        this.recoveryAttempts++;
        this.reconciledAt = reconciledAt;
        this.updatedAt = reconciledAt;
    }

    public void reconcileStatus(ReservationStatus status) {
        if (isFinalStatus(this.status) && this.status != status) {
            return;
        }
        if (this.status == status) {
            return;
        }
        this.status = status;
        this.updatedAt = Instant.now();
        if (status == ReservationStatus.CONFIRMED) {
            this.confirmedAt = Instant.now();
        }
        if (status == ReservationStatus.CANCELLED) {
            this.cancelledAt = Instant.now();
        }
    }

    private boolean isFinalStatus(ReservationStatus status) {
        return status == ReservationStatus.CONFIRMED
            || status == ReservationStatus.CANCELLED
            || status == ReservationStatus.EXPIRED
            || status == ReservationStatus.INVALID;
    }

    ReservationProcessJpaEntity(ReservationProcess process, UserAccountJpaEntity owner) {
        this.id = process.id();
        this.owner = owner;
        this.externalPatientId = process.externalPatientId();
        this.holdId = process.holdId();
        this.reservationProcessId = process.reservationProcessId();
        this.reservationId = process.reservationId();
        this.professionalId = process.professionalId();
        this.appointmentDate = process.appointmentDate();
        this.startTime = process.startTime();
        this.endTime = process.endTime();
        this.status = process.status();
        this.expiresAt = process.expiresAt();
        this.createdAt = process.createdAt();
        this.updatedAt = process.updatedAt();
        this.confirmedAt = process.confirmedAt();
        this.cancelledAt = process.cancelledAt();
        this.requestEventId = null;
    }

    ReservationProcess toDomain() {
        // Convierte el FK relacional al ID simple que usa el dominio.
        return new ReservationProcess(
            id,
            owner.getId(),
            externalPatientId,
            holdId,
            reservationProcessId,
            reservationId,
            professionalId,
            appointmentDate,
            startTime,
            endTime,
            status,
            expiresAt,
            createdAt,
            updatedAt,
            confirmedAt,
            cancelledAt
        );
    }
}
