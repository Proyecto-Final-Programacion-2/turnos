package um.edu.ar.turnos_programacion2.application.reservation;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import um.edu.ar.turnos_programacion2.domain.reservation.AppointmentPage;
import um.edu.ar.turnos_programacion2.domain.reservation.CentralAppointment;
import um.edu.ar.turnos_programacion2.domain.reservation.model.ReservationStatus;
import um.edu.ar.turnos_programacion2.domain.reservation.port.out.CatedraAppointmentPort;
import um.edu.ar.turnos_programacion2.infrastructure.persistence.reservation.ReservationProcessJpaEntity;
import um.edu.ar.turnos_programacion2.infrastructure.persistence.reservation.SpringDataReservationProcessRepository;

import java.time.Instant;
import java.util.List;

@Service
@EnableScheduling
public class ReservationRecoveryService implements ApplicationRunner {

    static final int MAX_RECOVERY_ATTEMPTS = 3;

    private final SpringDataReservationProcessRepository processRepository;
    private final CatedraAppointmentPort catedraAppointmentPort;

    public ReservationRecoveryService(
        SpringDataReservationProcessRepository processRepository,
        CatedraAppointmentPort catedraAppointmentPort
    ) {
        this.processRepository = processRepository;
        this.catedraAppointmentPort = catedraAppointmentPort;
    }

    @Override
    public void run(ApplicationArguments args) {
        recoverPendingProcesses();
    }

    @Scheduled(fixedDelayString = "${app.reservation.recovery-delay:300000}")
    public void scheduledRecovery() {
        recoverPendingProcesses();
    }

    @Transactional
    public void recoverPendingProcesses() {
        List<ReservationProcessJpaEntity> pending = processRepository.findByStatusIn(List.of(
            ReservationStatus.HELD,
            ReservationStatus.WAITING_FOR_PHONE,
            ReservationStatus.PHONE_REJECTED
        ));
        Instant now = Instant.now();
        for (ReservationProcessJpaEntity process : pending) {
            if (process.getExpiresAt().isBefore(now)
                || process.getExpiresAt().equals(now)) {
                process.reconcileStatus(ReservationStatus.EXPIRED);
                continue;
            }
            if (process.getRecoveryAttempts() >= MAX_RECOVERY_ATTEMPTS) {
                continue;
            }
            try {
                reconcileFromCentral(process);
            } catch (RuntimeException exception) {
                process.incrementRecoveryAttempt(Instant.now());
            }
        }
    }

    private void reconcileFromCentral(ReservationProcessJpaEntity process) {
        AppointmentPage page = catedraAppointmentPort.listAppointments(
            process.getExternalPatientId(),
            null,
            process.getAppointmentDate(),
            process.getAppointmentDate(),
            0,
            100
        );
        process.incrementRecoveryAttempt(Instant.now());

        CentralAppointment match = page.content().stream()
            .filter(appointment ->
                appointment.reservationProcessId().equals(process.reservationProcessIdValue()))
            .findFirst()
            .orElse(null);
        if (match == null) {
            return;
        }

        ReservationStatus status = switch (match.status()) {
            case "CONFIRMED" -> ReservationStatus.CONFIRMED;
            case "CANCELLED" -> ReservationStatus.CANCELLED;
            case "PHONE_PENDING" -> ReservationStatus.WAITING_FOR_PHONE;
            case "FAILED" -> ReservationStatus.INVALID;
            default -> null;
        };
        if (status == null) {
            return;
        }
        if (status == ReservationStatus.CONFIRMED
            && match.reservationId() != null) {
            process.setReservationId(match.reservationId());
        }
        process.reconcileStatus(status);
    }
}
