package ec.edu.upse.equipos.application;

import ec.edu.upse.equipos.domain.error.ErrorDominio;
import ec.edu.upse.equipos.domain.model.*;
import ec.edu.upse.equipos.domain.rules.ReglasPrestamo;
import ec.edu.upse.equipos.ports.out.EquipoRepositoryPort;
import ec.edu.upse.equipos.ports.out.RelojPort;
import ec.edu.upse.equipos.ports.out.SolicitudRepositoryPort;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class GestionSolicitudesService {

    private final EquipoRepositoryPort equipoRepo;
    private final SolicitudRepositoryPort solicitudRepo;
    private final RelojPort reloj;

    public GestionSolicitudesService(
            EquipoRepositoryPort equipoRepo,
            SolicitudRepositoryPort solicitudRepo,
            RelojPort reloj
    ) {
        this.equipoRepo = equipoRepo;
        this.solicitudRepo = solicitudRepo;
        this.reloj = reloj;
    }

    public Solicitud crearSolicitud(
            String equipoId,
            String solicitanteAutenticado,
            LocalDateTime inicio,
            LocalDateTime fin,
            String motivo
    ) {
        Equipo equipo = equipoRepo.buscarPorId(equipoId)
                .orElseThrow(() -> new OperacionRechazadaException(404, "Unidad no encontrada: " + equipoId));

        Periodo periodo;
        try {
            periodo = new Periodo(inicio, fin);
        } catch (IllegalArgumentException e) {
            throw new OperacionRechazadaException(400, e.getMessage());
        }

        String nuevoId = "SOL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        var resultado = ReglasPrestamo.crearSolicitud(
                nuevoId,
                equipo,
                solicitanteAutenticado,
                periodo,
                motivo,
                solicitudRepo.listarPorSolicitante(solicitanteAutenticado),
                solicitudRepo.listarPorEquipo(equipoId),
                reloj.ahora()
        );

        return extraerOGuardar(resultado);
    }

    public Solicitud aprobar(String solicitudId) {
        Solicitud actual = obtenerSolicitud(solicitudId);
        Equipo equipo = equipoRepo.buscarPorId(actual.equipoId())
                .orElseThrow(() -> new OperacionRechazadaException(404, "Unidad no encontrada: " + actual.equipoId()));

        var resultado = ReglasPrestamo.aprobar(
                actual,
                equipo,
                solicitudRepo.listarPorSolicitante(actual.solicitanteUsername()),
                solicitudRepo.listarPorEquipo(actual.equipoId()),
                reloj.ahora()
        );
        return extraerOGuardar(resultado);
    }

    public Solicitud rechazar(String solicitudId) {
        Solicitud actual = obtenerSolicitud(solicitudId);
        return extraerOGuardar(ReglasPrestamo.rechazar(actual, reloj.ahora()));
    }

    public Solicitud cancelar(String solicitudId, String solicitanteAutenticado) {
        Solicitud actual = obtenerSolicitud(solicitudId);
        return extraerOGuardar(ReglasPrestamo.cancelar(actual, solicitanteAutenticado, reloj.ahora()));
    }

    public Solicitud registrarEntrega(String solicitudId) {
        Solicitud actual = obtenerSolicitud(solicitudId);
        Equipo equipo = equipoRepo.buscarPorId(actual.equipoId())
                .orElseThrow(() -> new OperacionRechazadaException(404, "Unidad no encontrada: " + actual.equipoId()));
        return extraerOGuardar(ReglasPrestamo.registrarEntrega(actual, equipo, reloj.ahora()));
    }

    public Solicitud registrarDevolucion(String solicitudId) {
        Solicitud actual = obtenerSolicitud(solicitudId);
        return extraerOGuardar(ReglasPrestamo.registrarDevolucion(actual, reloj.ahora()));
    }

    public Solicitud consultarPorIdSegunPerfil(String solicitudId, String usuarioAutenticado, boolean esLaboratorista) {
        Solicitud s = obtenerSolicitud(solicitudId);
        if (!esLaboratorista && !s.solicitanteUsername().equals(usuarioAutenticado)) {
            throw new OperacionRechazadaException(403, "No tiene permiso para consultar solicitudes de otro solicitante.");
        }
        return s;
    }

    public List<Solicitud> listarPorSolicitante(String solicitanteAutenticado, EstadoSolicitud estado) {
        return solicitudRepo.listarPorSolicitante(solicitanteAutenticado).stream()
                .filter(s -> estado == null || s.estado() == estado)
                .toList();
    }

    public List<Solicitud> listarTodasFiltradas(
            EstadoSolicitud estado,
            String equipoId,
            String solicitante,
            LocalDateTime desde,
            LocalDateTime hasta
    ) {
        return solicitudRepo.listarTodas().stream()
                .filter(s -> estado == null || s.estado() == estado)
                .filter(s -> equipoId == null || equipoId.isBlank() || s.equipoId().equalsIgnoreCase(equipoId))
                .filter(s -> solicitante == null || solicitante.isBlank() || s.solicitanteUsername().equalsIgnoreCase(solicitante))
                .filter(s -> desde == null || !s.periodo().fin().isBefore(desde))
                .filter(s -> hasta == null || !s.periodo().inicio().isAfter(hasta))
                .toList();
    }

    private Solicitud obtenerSolicitud(String id) {
        return solicitudRepo.buscarPorId(id)
                .orElseThrow(() -> new OperacionRechazadaException(404, "Solicitud no encontrada: " + id));
    }

    private Solicitud extraerOGuardar(Resultado<Solicitud, ErrorDominio> resultado) {
        return switch (resultado) {
            case Resultado.Ok<Solicitud, ErrorDominio>(var sol) -> solicitudRepo.guardar(sol);
            case Resultado.Err<Solicitud, ErrorDominio>(var err) -> {
                int status = (err instanceof ErrorDominio.AccesoDenegado) ? 403 : 409;
                throw new OperacionRechazadaException(status, err.mensaje());
            }
        };
    }
}