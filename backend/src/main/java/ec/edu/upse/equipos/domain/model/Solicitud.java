package ec.edu.upse.equipos.domain.model;

import java.time.LocalDateTime;
import java.util.Objects;

public record Solicitud(
        String id,
        String equipoId,
        String solicitanteUsername,
        Periodo periodo,
        String motivo,
        EstadoSolicitud estado,
        LocalDateTime creadaEn,
        LocalDateTime resueltaEn,
        LocalDateTime canceladaEn,
        LocalDateTime entregadaEn,
        LocalDateTime devueltaEn
) {
    public Solicitud {
        Objects.requireNonNull(id, "El id de solicitud es obligatorio");
        Objects.requireNonNull(equipoId, "El equipoId es obligatorio");
        Objects.requireNonNull(solicitanteUsername, "El solicitante es obligatorio");
        Objects.requireNonNull(periodo, "El periodo es obligatorio");
        Objects.requireNonNull(estado, "El estado es obligatorio");
        Objects.requireNonNull(creadaEn, "La fecha de creación es obligatoria");
    }

    public static Solicitud nueva(
            String id,
            String equipoId,
            String solicitanteUsername,
            Periodo periodo,
            String motivo,
            LocalDateTime ahora
    ) {
        return new Solicitud(
                id, equipoId, solicitanteUsername, periodo, motivo,
                EstadoSolicitud.PENDIENTE, ahora, null, null, null, null
        );
    }

    public Solicitud aprobar(LocalDateTime ahora) {
        return new Solicitud(id, equipoId, solicitanteUsername, periodo, motivo,
                EstadoSolicitud.APROBADA, creadaEn, ahora, canceladaEn, entregadaEn, devueltaEn);
    }

    public Solicitud rechazar(LocalDateTime ahora) {
        return new Solicitud(id, equipoId, solicitanteUsername, periodo, motivo,
                EstadoSolicitud.RECHAZADA, creadaEn, ahora, canceladaEn, entregadaEn, devueltaEn);
    }

    public Solicitud cancelar(LocalDateTime ahora) {
        return new Solicitud(id, equipoId, solicitanteUsername, periodo, motivo,
                EstadoSolicitud.CANCELADA, creadaEn, resueltaEn, ahora, entregadaEn, devueltaEn);
    }

    public Solicitud entregar(LocalDateTime ahora) {
        return new Solicitud(id, equipoId, solicitanteUsername, periodo, motivo,
                EstadoSolicitud.ENTREGADA, creadaEn, resueltaEn, canceladaEn, ahora, devueltaEn);
    }

    public Solicitud devolver(LocalDateTime ahora) {
        return new Solicitud(id, equipoId, solicitanteUsername, periodo, motivo,
                EstadoSolicitud.DEVUELTA, creadaEn, resueltaEn, canceladaEn, entregadaEn, ahora);
    }
}
