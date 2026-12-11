package ec.edu.upse.equipos.domain.model;

public enum EstadoSolicitud {
    PENDIENTE,
    APROBADA,
    RECHAZADA,
    CANCELADA,
    ENTREGADA,
    DEVUELTA;

    public boolean esTerminal() {
        return this == RECHAZADA || this == CANCELADA || this == DEVUELTA;
    }

    public boolean bloqueaDisponibilidad() {
        return this == APROBADA || this == ENTREGADA;
    }
}
