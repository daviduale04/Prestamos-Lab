package ec.edu.upse.equipos.adapters.out.persistence;

import ec.edu.upse.equipos.domain.model.EstadoSolicitud;
import ec.edu.upse.equipos.domain.model.Periodo;
import ec.edu.upse.equipos.domain.model.Solicitud;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "solicitudes", indexes = {
        @Index(name = "idx_solicitud_equipo", columnList = "equipoId"),
        @Index(name = "idx_solicitud_solicitante", columnList = "solicitanteUsername")
})
public class SolicitudJpaEntity {

    @Id
    @Column(length = 40)
    private String id;

    @Column(nullable = false, length = 40)
    private String equipoId;

    @Column(nullable = false, length = 80)
    private String solicitanteUsername;

    @Column(nullable = false)
    private LocalDateTime inicio;

    @Column(nullable = false)
    private LocalDateTime fin;

    @Column(length = 500)
    private String motivo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoSolicitud estado;

    @Column(nullable = false)
    private LocalDateTime creadaEn;

    private LocalDateTime resueltaEn;
    private LocalDateTime canceladaEn;
    private LocalDateTime entregadaEn;
    private LocalDateTime devueltaEn;

    protected SolicitudJpaEntity() {}

    public static SolicitudJpaEntity fromDomain(Solicitud s) {
        SolicitudJpaEntity e = new SolicitudJpaEntity();
        e.id = s.id();
        e.equipoId = s.equipoId();
        e.solicitanteUsername = s.solicitanteUsername();
        e.inicio = s.periodo().inicio();
        e.fin = s.periodo().fin();
        e.motivo = s.motivo();
        e.estado = s.estado();
        e.creadaEn = s.creadaEn();
        e.resueltaEn = s.resueltaEn();
        e.canceladaEn = s.canceladaEn();
        e.entregadaEn = s.entregadaEn();
        e.devueltaEn = s.devueltaEn();
        return e;
    }

    public Solicitud toDomain() {
        return new Solicitud(
                id,
                equipoId,
                solicitanteUsername,
                new Periodo(inicio, fin),
                motivo,
                estado,
                creadaEn,
                resueltaEn,
                canceladaEn,
                entregadaEn,
                devueltaEn
        );
    }
}