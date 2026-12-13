package ec.edu.upse.equipos.ports.out;

import ec.edu.upse.equipos.domain.model.Equipo;
import java.util.List;
import java.util.Optional;

public interface EquipoRepositoryPort {
    Equipo guardar(Equipo equipo);
    Optional<Equipo> buscarPorId(String id);
    List<Equipo> listarTodos();
}