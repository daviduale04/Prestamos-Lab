package ec.edu.upse.equipos.adapters.out.persistence;

import ec.edu.upse.equipos.domain.model.Equipo;
import ec.edu.upse.equipos.ports.out.EquipoRepositoryPort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
@Transactional
public class JpaEquipoRepositoryAdapter implements EquipoRepositoryPort {

    private final SpringDataEquipoRepository jpaRepo;

    public JpaEquipoRepositoryAdapter(SpringDataEquipoRepository jpaRepo) {
        this.jpaRepo = jpaRepo;
    }

    @Override
    public Equipo guardar(Equipo equipo) {
        return jpaRepo.saveAndFlush(EquipoJpaEntity.fromDomain(equipo)).toDomain();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Equipo> buscarPorId(String id) {
        return jpaRepo.findById(id).map(EquipoJpaEntity::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Equipo> listarTodos() {
        return jpaRepo.findAll().stream().map(EquipoJpaEntity::toDomain).toList();
    }
}