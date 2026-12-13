package ec.edu.upse.equipos.adapters.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SpringDataSolicitudRepository extends JpaRepository<SolicitudJpaEntity, String> {
    List<SolicitudJpaEntity> findBySolicitanteUsernameOrderByCreadaEnDesc(String solicitanteUsername);
    List<SolicitudJpaEntity> findByEquipoId(String equipoId);
    List<SolicitudJpaEntity> findAllByOrderByCreadaEnDesc();
}