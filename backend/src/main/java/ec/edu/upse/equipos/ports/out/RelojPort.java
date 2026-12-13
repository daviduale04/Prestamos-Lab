package ec.edu.upse.equipos.ports.out;

import java.time.LocalDateTime;

@FunctionalInterface
public interface RelojPort {
    LocalDateTime ahora();
}