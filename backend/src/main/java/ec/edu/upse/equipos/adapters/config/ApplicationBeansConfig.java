package ec.edu.upse.equipos.adapters.config;

import ec.edu.upse.equipos.application.GestionCatalogoService;
import ec.edu.upse.equipos.application.GestionSolicitudesService;
import ec.edu.upse.equipos.domain.model.Equipo;
import ec.edu.upse.equipos.ports.out.EquipoRepositoryPort;
import ec.edu.upse.equipos.ports.out.RelojPort;
import ec.edu.upse.equipos.ports.out.SolicitudRepositoryPort;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

@Configuration
public class ApplicationBeansConfig {

    @Bean
    public RelojPort relojPort() {
        return () -> LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);
    }

    @Bean
    public GestionCatalogoService gestionCatalogoService(
            EquipoRepositoryPort equipoRepo,
            SolicitudRepositoryPort solicitudRepo
    ) {
        return new GestionCatalogoService(equipoRepo, solicitudRepo);
    }

    @Bean
    public GestionSolicitudesService gestionSolicitudesService(
            EquipoRepositoryPort equipoRepo,
            SolicitudRepositoryPort solicitudRepo,
            RelojPort relojPort
    ) {
        return new GestionSolicitudesService(equipoRepo, solicitudRepo, relojPort);
    }

    @Bean
    @Profile("!test")
    public CommandLineRunner cargarCatalogoSinteticoInicial(EquipoRepositoryPort equipoRepo) {
        return args -> {
            if (equipoRepo.listarTodos().isEmpty()) {
                equipoRepo.guardar(new Equipo("EQ-LAP-01", "Laptop Dell Latitude 5440", "Intel Core i7, 16GB RAM, SSD 512GB - Lab Redes", true));
                equipoRepo.guardar(new Equipo("EQ-LAP-02", "Laptop Lenovo ThinkPad T14", "Ryzen 7 Pro, 16GB RAM - Lab Software", true));
                equipoRepo.guardar(new Equipo("EQ-PRY-01", "Proyector Epson PowerLite X49", "3600 Lúmenes HDMI/VGA - Sala Audiovisual", true));
                equipoRepo.guardar(new Equipo("EQ-KIT-01", "Kit Osciloscopio Digital Tektronix", "100MHz 2 Canales (En mantenimiento preventivo)", false));
            }
        };
    }
}