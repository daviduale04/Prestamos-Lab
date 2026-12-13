package ec.edu.upse.equipos.adapters.in.web;

import ec.edu.upse.equipos.application.GestionSolicitudesService;
import ec.edu.upse.equipos.domain.model.EstadoSolicitud;
import ec.edu.upse.equipos.domain.model.Solicitud;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/solicitudes")
public class SolicitudController {

    private final GestionSolicitudesService solicitudesService;

    public SolicitudController(GestionSolicitudesService solicitudesService) {
        this.solicitudesService = solicitudesService;
    }

    /**
     * Nótese que NO existe campo userId/solicitante en este DTO:
     * la identidad se deriva estrictamente de Authentication en el servidor (FR-02, FR-12).
     */
    public record CrearSolicitudRequest(
            @NotBlank(message = "El equipoId es obligatorio") String equipoId,
            @NotNull(message = "La fecha de inicio es obligatoria") LocalDateTime inicio,
            @NotNull(message = "La fecha de fin es obligatoria") LocalDateTime fin,
            String motivo
    ) {}

    @PostMapping
    @PreAuthorize("hasRole('SOLICITANTE')")
    public ResponseEntity<Solicitud> crear(
            @Valid @RequestBody CrearSolicitudRequest req,
            Authentication auth
    ) {
        Solicitud creada = solicitudesService.crearSolicitud(
                req.equipoId(),
                auth.getName(),
                req.inicio(),
                req.fin(),
                req.motivo()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @GetMapping
    public List<Solicitud> listar(
            @RequestParam(required = false) EstadoSolicitud estado,
            @RequestParam(required = false) String equipoId,
            @RequestParam(required = false) String solicitante,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime hasta,
            Authentication auth
    ) {
        if (esLaboratorista(auth)) {
            return solicitudesService.listarTodasFiltradas(estado, equipoId, solicitante, desde, hasta);
        }
        return solicitudesService.listarPorSolicitante(auth.getName(), estado);
    }

    @GetMapping("/{id}")
    public Solicitud obtenerPorId(@PathVariable String id, Authentication auth) {
        return solicitudesService.consultarPorIdSegunPerfil(id, auth.getName(), esLaboratorista(auth));
    }

    @PostMapping("/{id}/cancelar")
    @PreAuthorize("hasRole('SOLICITANTE')")
    public Solicitud cancelar(@PathVariable String id, Authentication auth) {
        return solicitudesService.cancelar(id, auth.getName());
    }

    @PostMapping("/{id}/aprobar")
    @PreAuthorize("hasRole('LABORATORISTA')")
    public Solicitud aprobar(@PathVariable String id) {
        return solicitudesService.aprobar(id);
    }

    @PostMapping("/{id}/rechazar")
    @PreAuthorize("hasRole('LABORATORISTA')")
    public Solicitud rechazar(@PathVariable String id) {
        return solicitudesService.rechazar(id);
    }

    @PostMapping("/{id}/entregar")
    @PreAuthorize("hasRole('LABORATORISTA')")
    public Solicitud entregar(@PathVariable String id) {
        return solicitudesService.registrarEntrega(id);
    }

    @PostMapping("/{id}/devolver")
    @PreAuthorize("hasRole('LABORATORISTA')")
    public Solicitud devolver(@PathVariable String id) {
        return solicitudesService.registrarDevolucion(id);
    }

    private boolean esLaboratorista(Authentication auth) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_LABORATORISTA"));
    }
}