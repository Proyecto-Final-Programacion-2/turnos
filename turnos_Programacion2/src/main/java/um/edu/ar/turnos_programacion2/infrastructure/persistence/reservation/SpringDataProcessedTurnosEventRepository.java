package um.edu.ar.turnos_programacion2.infrastructure.persistence.reservation;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataProcessedTurnosEventRepository
    extends JpaRepository<ProcessedTurnosEventJpaEntity, String> {
}
