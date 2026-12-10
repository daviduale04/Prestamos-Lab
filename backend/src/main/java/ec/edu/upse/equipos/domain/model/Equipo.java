package ec.edu.upse.equipos.domain.model;

import java.util.Objects;

public record Equipo(
        String id,
        String nombre,
        String descripcion,
        boolean operativo
) {
    public Equipo {
        Objects.requireNonNull(id, "El id del equipo es obligatorio");
        Objects.requireNonNull(nombre, "El nombre del equipo es obligatorio");
        if (id.isBlank() || nombre.isBlank()) {
            throw new IllegalArgumentException("El id y nombre del equipo no pueden estar vacíos");
        }
    }
}
