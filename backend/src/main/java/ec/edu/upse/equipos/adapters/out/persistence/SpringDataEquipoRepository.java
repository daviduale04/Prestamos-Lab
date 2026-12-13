package ec.edu.upse.equipos.adapters.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataEquipoRepository extends JpaRepository<EquipoJpaEntity, String> {
}