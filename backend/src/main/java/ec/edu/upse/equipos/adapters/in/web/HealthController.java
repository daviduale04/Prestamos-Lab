package ec.edu.upse.equipos.adapters.in.web;

import ec.edu.upse.equipos.ports.out.EquipoRepositoryPort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final EquipoRepositoryPort equipoRepo;

    public HealthController(EquipoRepositoryPort equipoRepo) {
        this.equipoRepo = equipoRepo;
    }

    @GetMapping
    public ResponseEntity<?> health() {
        int totalUnidades = equipoRepo.listarTodos().size();
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "database", "CONNECTED",
                "unidadesRegistradas", totalUnidades
        ));
    }
}