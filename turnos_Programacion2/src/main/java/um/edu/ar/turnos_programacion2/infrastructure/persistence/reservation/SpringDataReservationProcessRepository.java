package um.edu.ar.turnos_programacion2.infrastructure.persistence.reservation;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

// Spring Data implementa la busqueda incluyendo el dueño como parte de la condicion.
public interface SpringDataReservationProcessRepository extends JpaRepository<ReservationProcessJpaEntity, Long> {
    Optional<ReservationProcessJpaEntity> findByReservationProcessIdAndOwner_Id(
        String reservationProcessId,
        Long ownerId
    );

    Optional<ReservationProcessJpaEntity> findByReservationProcessId(String reservationProcessId);

    Optional<ReservationProcessJpaEntity> findByHoldId(String holdId);

    @Query("select p from ReservationProcessJpaEntity p where p.status in :statuses")
    List<ReservationProcessJpaEntity> findByStatusIn(
        @Param("statuses") List<um.edu.ar.turnos_programacion2.domain.reservation.model.ReservationStatus> statuses
    );
}
