package ec.edu.upse.equipos.adapters.in.web;

import ec.edu.upse.equipos.application.GestionCatalogoService;
import ec.edu.upse.equipos.domain.model.Equipo;
import ec.edu.upse.equipos.domain.model.EstadoSolicitud;
import ec.edu.upse.equipos.ports.out.SolicitudRepositoryPort;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/equipos")
public class EquipoController {

    private final GestionCatalogoService catalogoService;
    private final SolicitudRepositoryPort solicitudRepo;

    public EquipoController(GestionCatalogoService catalogoService, SolicitudRepositoryPort solicitudRepo) {
        this.catalogoService = catalogoService;
        this.solicitudRepo = solicitudRepo;
    }

    public record EquipoRequest(
            @NotBlank(message = "El identificador de unidad es obligatorio") String id,
            @NotBlank(message = "El nombre es obligatorio") String nombre,
            String descripcion,
            boolean operativo
    ) {}

    public record EquipoUpdateRequest(
            @NotBlank(message = "El nombre es obligatorio") String nombre,
            String descripcion,
            boolean operativo
    ) {}

    public record OcupacionResumen(
            String equipoId,
            EstadoSolicitud estado,
            LocalDateTime inicio,
            LocalDateTime fin
    ) {}

    @GetMapping
    public List<Equipo> listar() {
        return catalogoService.listarCatalogo();
    }

    @GetMapping("/ocupaciones")
    public List<OcupacionResumen> listarOcupacionesActivas() {
        return solicitudRepo.listarTodas().stream()
                .filter(s -> s.estado() == EstadoSolicitud.APROBADA || s.estado() == EstadoSolicitud.ENTREGADA)
                .map(s -> new OcupacionResumen(s.equipoId(), s.estado(), s.periodo().inicio(), s.periodo().fin()))
                .toList();
    }

    @GetMapping("/{id}/disponibilidad")
    public Map<String, Object> disponibilidad(
            @PathVariable String id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime inicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fin
    ) {
        boolean disponible = catalogoService.consultarDisponibilidad(id, inicio, fin);
        return Map.of("equipoId", id, "disponible", disponible);
    }

    @PostMapping
    @PreAuthorize("hasRole('LABORATORISTA')")
    public ResponseEntity<Equipo> crear(@Valid @RequestBody EquipoRequest req) {
        Equipo creado = catalogoService.registrarUnidad(req.id(), req.nombre(), req.descripcion(), req.operativo());
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('LABORATORISTA')")
    public Equipo actualizar(@PathVariable String id, @Valid @RequestBody EquipoUpdateRequest req) {
        return catalogoService.actualizarUnidad(id, req.nombre(), req.descripcion(), req.operativo());
    }

    @PatchMapping("/{id}/desactivar")
    @PreAuthorize("hasRole('LABORATORISTA')")
    public Equipo desactivar(@PathVariable String id) {
        return catalogoService.desactivarUnidad(id);
    }
}