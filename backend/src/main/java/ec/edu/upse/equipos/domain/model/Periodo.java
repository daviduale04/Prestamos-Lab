package ec.edu.upse.equipos.domain.model;

import java.time.LocalDateTime;
import java.util.Objects;

public record Periodo(LocalDateTime inicio, LocalDateTime fin) {
    public Periodo {
        Objects.requireNonNull(inicio, "La fecha de inicio es obligatoria");
        Objects.requireNonNull(fin, "La fecha de fin es obligatoria");
        if (!inicio.isBefore(fin)) {
            throw new IllegalArgumentException("La fecha de inicio debe ser estrictamente anterior al fin");
        }
    }

    /**
     * FR-07: Periodos contiguos (fin == inicio) NO se traslapan.
     * Intervalos semiabiertos [inicio, fin) se traslapan si y solo si:
     * this.inicio < otro.fin && otro.inicio < this.fin
     */
    public boolean seTraslapaCon(Periodo otro) {
        Objects.requireNonNull(otro, "El periodo a comparar no puede ser nulo");
        return this.inicio.isBefore(otro.fin) && otro.inicio.isBefore(this.fin);
    }
}
