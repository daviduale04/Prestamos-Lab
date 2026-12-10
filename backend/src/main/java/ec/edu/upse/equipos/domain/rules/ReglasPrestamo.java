package ec.edu.upse.equipos.domain.rules;

import ec.edu.upse.equipos.domain.error.ErrorDominio;
import ec.edu.upse.equipos.domain.model.*;

import java.time.LocalDateTime;
import java.util.List;

public final class ReglasPrestamo {

    private ReglasPrestamo() {}

    /**
     * FR-08: Un préstamo ENTREGADO, no devuelto y vencido (fin < ahora) bloquea nuevas solicitudes.
     */
    public static boolean esSolicitanteElegible(List<Solicitud> solicitudesDelSolicitante, LocalDateTime ahora) {
        return solicitudesDelSolicitante.stream()
                .noneMatch(s -> s.estado() == EstadoSolicitud.ENTREGADA
                        && s.periodo().fin().isBefore(ahora));
    }

    /**
     * FR-06 & FR-07: Unidad disponible si está operativa y no tiene solicitudes APROBADAS o ENTREGADAS traslapadas.
     */
    public static boolean estaUnidadDisponible(
            Equipo equipo,
            Periodo periodoSolicitado,
            List<Solicitud> solicitudesDeLaUnidad
    ) {
        if (!equipo.operativo()) {
            return false;
        }
        return solicitudesDeLaUnidad.stream()
                .filter(s -> s.estado().bloqueaDisponibilidad())
                .noneMatch(s -> s.periodo().seTraslapaCon(periodoSolicitado));
    }

    /**
     * FR-02, FR-06, FR-07, FR-08: Evalúa creación pura de solicitud.
     */
    public static Resultado<Solicitud, ErrorDominio> crearSolicitud(
            String nuevaSolicitudId,
            Equipo equipo,
            String solicitanteUsername,
            Periodo periodo,
            String motivo,
            List<Solicitud> solicitudesDelSolicitante,
            List<Solicitud> solicitudesDeLaUnidad,
            LocalDateTime ahora
    ) {
        if (!equipo.operativo()) {
            return Resultado.err(new ErrorDominio.EquipoFueraDeServicio(equipo.id()));
        }
        if (!esSolicitanteElegible(solicitudesDelSolicitante, ahora)) {
            return Resultado.err(new ErrorDominio.SolicitanteConPrestamoVencido(solicitanteUsername));
        }
        if (!estaUnidadDisponible(equipo, periodo, solicitudesDeLaUnidad)) {
            return Resultado.err(new ErrorDominio.PeriodoTraslapado(equipo.id()));
        }
        return Resultado.ok(Solicitud.nueva(nuevaSolicitudId, equipo.id(), solicitanteUsername, periodo, motivo, ahora));
    }

    /**
     * FR-04, FR-07, FR-08: Aprobar solicitud PENDIENTE.
     */
    public static Resultado<Solicitud, ErrorDominio> aprobar(
            Solicitud solicitud,
            Equipo equipo,
            List<Solicitud> solicitudesDelSolicitante,
            List<Solicitud> solicitudesDeLaUnidad,
            LocalDateTime ahora
    ) {
        if (solicitud.estado() != EstadoSolicitud.PENDIENTE) {
            return Resultado.err(new ErrorDominio.TransicionInvalida(solicitud.estado().name(), "APROBAR"));
        }
        if (!equipo.operativo()) {
            return Resultado.err(new ErrorDominio.EquipoFueraDeServicio(equipo.id()));
        }
        if (!esSolicitanteElegible(solicitudesDelSolicitante, ahora)) {
            return Resultado.err(new ErrorDominio.SolicitanteConPrestamoVencido(solicitud.solicitanteUsername()));
        }
        List<Solicitud> otrasDeLaUnidad = solicitudesDeLaUnidad.stream()
                .filter(s -> !s.id().equals(solicitud.id()))
                .toList();
        if (!estaUnidadDisponible(equipo, solicitud.periodo(), otrasDeLaUnidad)) {
            return Resultado.err(new ErrorDominio.PeriodoTraslapado(equipo.id()));
        }
        return Resultado.ok(solicitud.aprobar(ahora));
    }

    /**
     * FR-04: Rechazar solicitud PENDIENTE.
     */
    public static Resultado<Solicitud, ErrorDominio> rechazar(Solicitud solicitud, LocalDateTime ahora) {
        if (solicitud.estado() != EstadoSolicitud.PENDIENTE) {
            return Resultado.err(new ErrorDominio.TransicionInvalida(solicitud.estado().name(), "RECHAZAR"));
        }
        return Resultado.ok(solicitud.rechazar(ahora));
    }

    /**
     * FR-04 & FR-12: Cancelar solicitud propia PENDIENTE o APROBADA antes de entrega.
     */
    public static Resultado<Solicitud, ErrorDominio> cancelar(
            Solicitud solicitud,
            String usuarioAutenticado,
            LocalDateTime ahora
    ) {
        if (!solicitud.solicitanteUsername().equals(usuarioAutenticado)) {
            return Resultado.err(new ErrorDominio.AccesoDenegado("Solo el solicitante propietario puede cancelar esta solicitud."));
        }
        if (solicitud.estado() != EstadoSolicitud.PENDIENTE && solicitud.estado() != EstadoSolicitud.APROBADA) {
            return Resultado.err(new ErrorDominio.TransicionInvalida(solicitud.estado().name(), "CANCELAR"));
        }
        return Resultado.ok(solicitud.cancelar(ahora));
    }

    /**
     * FR-05: Entregar solicitud APROBADA en el inicio o durante el periodo aprobado, con unidad operativa.
     */
    public static Resultado<Solicitud, ErrorDominio> registrarEntrega(
            Solicitud solicitud,
            Equipo equipo,
            LocalDateTime ahora
    ) {
        if (solicitud.estado() != EstadoSolicitud.APROBADA) {
            return Resultado.err(new ErrorDominio.TransicionInvalida(solicitud.estado().name(), "ENTREGAR"));
        }
        if (!equipo.operativo()) {
            return Resultado.err(new ErrorDominio.EquipoFueraDeServicio(equipo.id()));
        }
        boolean enPeriodoAprobado = !ahora.isBefore(solicitud.periodo().inicio())
                && ahora.isBefore(solicitud.periodo().fin());
        if (!enPeriodoAprobado) {
            return Resultado.err(new ErrorDominio.EntregaFueraDePeriodo(solicitud.id()));
        }
        return Resultado.ok(solicitud.entregar(ahora));
    }

    /**
     * FR-05: Devolver solicitud ENTREGADA (siempre permitido tras entrega, registra fecha efectiva).
     */
    public static Resultado<Solicitud, ErrorDominio> registrarDevolucion(
            Solicitud solicitud,
            LocalDateTime ahora
    ) {
        if (solicitud.estado() != EstadoSolicitud.ENTREGADA) {
            return Resultado.err(new ErrorDominio.TransicionInvalida(solicitud.estado().name(), "DEVOLVER"));
        }
        return Resultado.ok(solicitud.devolver(ahora));
    }
}
