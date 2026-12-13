package ec.edu.upse.equipos.adapters.out.persistence;

import ec.edu.upse.equipos.domain.model.Solicitud;
import ec.edu.upse.equipos.ports.out.SolicitudRepositoryPort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
@Transactional
public class JpaSolicitudRepositoryAdapter implements SolicitudRepositoryPort {

    private final SpringDataSolicitudRepository jpaRepo;

    public JpaSolicitudRepositoryAdapter(SpringDataSolicitudRepository jpaRepo) {
        this.jpaRepo = jpaRepo;
    }

    @Override
    public Solicitud guardar(Solicitud solicitud) {
        return jpaRepo.saveAndFlush(SolicitudJpaEntity.fromDomain(solicitud)).toDomain();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Solicitud> buscarPorId(String id) {
        return jpaRepo.findById(id).map(SolicitudJpaEntity::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Solicitud> listarPorSolicitante(String solicitanteUsername) {
        return jpaRepo.findBySolicitanteUsernameOrderByCreadaEnDesc(solicitanteUsername)
                .stream().map(SolicitudJpaEntity::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Solicitud> listarPorEquipo(String equipoId) {
        return jpaRepo.findByEquipoId(equipoId)
                .stream().map(SolicitudJpaEntity::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Solicitud> listarTodas() {
        return jpaRepo.findAllByOrderByCreadaEnDesc()
                .stream().map(SolicitudJpaEntity::toDomain).toList();
    }
}