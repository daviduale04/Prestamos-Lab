package ec.edu.upse.equipos.application;

import ec.edu.upse.equipos.domain.model.Equipo;
import ec.edu.upse.equipos.domain.model.Periodo;
import ec.edu.upse.equipos.domain.model.Solicitud;
import ec.edu.upse.equipos.domain.rules.ReglasPrestamo;
import ec.edu.upse.equipos.ports.out.EquipoRepositoryPort;
import ec.edu.upse.equipos.ports.out.SolicitudRepositoryPort;

import java.time.LocalDateTime;
import java.util.List;

public class GestionCatalogoService {

    private final EquipoRepositoryPort equipoRepo;
    private final SolicitudRepositoryPort solicitudRepo;

    public GestionCatalogoService(EquipoRepositoryPort equipoRepo, SolicitudRepositoryPort solicitudRepo) {
        this.equipoRepo = equipoRepo;
        this.solicitudRepo = solicitudRepo;
    }

    public Equipo registrarUnidad(String id, String nombre, String descripcion, boolean operativo) {
        if (equipoRepo.buscarPorId(id).isPresent()) {
            throw new OperacionRechazadaException(409, "Ya existe una unidad con identificador " + id);
        }
        return equipoRepo.guardar(new Equipo(id, nombre, descripcion, operativo));
    }

    public Equipo actualizarUnidad(String id, String nombre, String descripcion, boolean operativo) {
        Equipo existente = equipoRepo.buscarPorId(id)
                .orElseThrow(() -> new OperacionRechazadaException(404, "Unidad no encontrada: " + id));
        return equipoRepo.guardar(new Equipo(existente.id(), nombre, descripcion, operativo));
    }

    public Equipo desactivarUnidad(String id) {
        Equipo existente = equipoRepo.buscarPorId(id)
                .orElseThrow(() -> new OperacionRechazadaException(404, "Unidad no encontrada: " + id));
        return equipoRepo.guardar(new Equipo(existente.id(), existente.nombre(), existente.descripcion(), false));
    }

    public List<Equipo> listarCatalogo() {
        return equipoRepo.listarTodos();
    }

    public boolean consultarDisponibilidad(String equipoId, LocalDateTime inicio, LocalDateTime fin) {
        Equipo equipo = equipoRepo.buscarPorId(equipoId)
                .orElseThrow(() -> new OperacionRechazadaException(404, "Unidad no encontrada: " + equipoId));
        Periodo periodo;
        try {
            periodo = new Periodo(inicio, fin);
        } catch (IllegalArgumentException e) {
            throw new OperacionRechazadaException(400, e.getMessage());
        }
        List<Solicitud> solicitudes = solicitudRepo.listarPorEquipo(equipoId);
        return ReglasPrestamo.estaUnidadDisponible(equipo, periodo, solicitudes);
    }
}