package ec.edu.upse.equipos.adapters.out.persistence;

import ec.edu.upse.equipos.domain.model.Equipo;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "equipos")
public class EquipoJpaEntity {

    @Id
    @Column(length = 40)
    private String id;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(length = 500)
    private String descripcion;

    @Column(nullable = false)
    private boolean operativo;

    protected EquipoJpaEntity() {}

    public static EquipoJpaEntity fromDomain(Equipo equipo) {
        EquipoJpaEntity e = new EquipoJpaEntity();
        e.id = equipo.id();
        e.nombre = equipo.nombre();
        e.descripcion = equipo.descripcion();
        e.operativo = equipo.operativo();
        return e;
    }

    public Equipo toDomain() {
        return new Equipo(id, nombre, descripcion, operativo);
    }
}