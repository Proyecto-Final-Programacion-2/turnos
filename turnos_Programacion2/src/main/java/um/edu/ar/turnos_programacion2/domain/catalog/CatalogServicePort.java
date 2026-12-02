package um.edu.ar.turnos_programacion2.domain.catalog;

import java.util.Optional;

public interface CatalogServicePort {

    Optional<CatalogProfessional> findProfessional(long professionalId, String accessToken);
}
