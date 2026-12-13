package ec.edu.upse.equipos.ports.out;

import ec.edu.upse.equipos.domain.model.Solicitud;
import java.util.List;
import java.util.Optional;

public interface SolicitudRepositoryPort {
    Solicitud guardar(Solicitud solicitud);
    Optional<Solicitud> buscarPorId(String id);
    List<Solicitud> listarPorSolicitante(String solicitanteUsername);
    List<Solicitud> listarPorEquipo(String equipoId);
    List<Solicitud> listarTodas();
}