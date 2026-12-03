package um.edu.ar.turnos_programacion2.application.reservation;

import org.springframework.stereotype.Service;
import um.edu.ar.turnos_programacion2.domain.reservation.AppointmentPage;
import um.edu.ar.turnos_programacion2.domain.reservation.CentralAppointment;
import um.edu.ar.turnos_programacion2.domain.reservation.port.out.CatedraAppointmentPort;
import um.edu.ar.turnos_programacion2.domain.user.model.UserAccount;
import um.edu.ar.turnos_programacion2.domain.user.port.out.UserAccountRepository;
import um.edu.ar.turnos_programacion2.infrastructure.persistence.reservation.SpringDataReservationProcessRepository;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

@Service
public class ListOwnReservationsUseCase {

    private final CatedraAppointmentPort catedraAppointmentPort;
    private final UserAccountRepository userAccountRepository;
    private final SpringDataReservationProcessRepository processRepository;

    public ListOwnReservationsUseCase(
        CatedraAppointmentPort catedraAppointmentPort,
        UserAccountRepository userAccountRepository,
        SpringDataReservationProcessRepository processRepository
    ) {
        this.catedraAppointmentPort = catedraAppointmentPort;
        this.userAccountRepository = userAccountRepository;
        this.processRepository = processRepository;
    }

    public AppointmentPage list(
        long ownerUserId,
        String status,
        LocalDate from,
        LocalDate to,
        int page,
        int size
    ) {
        if (ownerUserId < 1) {
            throw new IllegalArgumentException("ownerUserId must be positive.");
        }
        if (page < 0) {
            throw new IllegalArgumentException("page must not be negative.");
        }
        if (size < 1 || size > 100) {
            throw new IllegalArgumentException("size must be between 1 and 100.");
        }
        if (from != null && to != null && to.isBefore(from)) {
            throw new IllegalArgumentException("to must not be before from.");
        }
        if (status != null && !Set.of(
            "PHONE_PENDING", "CONFIRMED", "CANCELLED", "FAILED"
        ).contains(status)) {
            throw new IllegalArgumentException("status is invalid.");
        }

        UserAccount owner = userAccountRepository.findById(ownerUserId)
            .orElseThrow(() -> new IllegalArgumentException("Authenticated user does not exist."));
        AppointmentPage central = catedraAppointmentPort.listAppointments(
            owner.externalPatientId(),
            status,
            from,
            to,
            page,
            size
        );

        Set<String> ownedProcessIds = new HashSet<>();
        processRepository.findAll().forEach(process -> {
            if (process.ownerIdValue().equals(ownerUserId)
                && process.reservationProcessIdValue() != null) {
                ownedProcessIds.add(process.reservationProcessIdValue());
            }
        });
        var owned = central.content().stream()
            .filter(appointment ->
                appointment.externalPatientId().equals(owner.externalPatientId())
                    && ownedProcessIds.contains(appointment.reservationProcessId()))
            .toList();
        return new AppointmentPage(
            owned,
            central.page(),
            central.size(),
            owned.size(),
            owned.isEmpty() ? 0 : (owned.size() + central.size() - 1) / central.size()
        );
    }
}
