package ec.edu.upse.equipos.domain.error;

public sealed interface ErrorDominio permits
        ErrorDominio.EquipoFueraDeServicio,
        ErrorDominio.PeriodoTraslapado,
        ErrorDominio.SolicitanteConPrestamoVencido,
        ErrorDominio.TransicionInvalida,
        ErrorDominio.EntregaFueraDePeriodo,
        ErrorDominio.AccesoDenegado {

    String mensaje();

    record EquipoFueraDeServicio(String equipoId) implements ErrorDominio {
        @Override
        public String mensaje() {
            return "El equipo " + equipoId + " está fuera de servicio y no admite reservas ni entregas.";
        }
    }

    record PeriodoTraslapado(String equipoId) implements ErrorDominio {
        @Override
        public String mensaje() {
            return "El equipo " + equipoId + " ya tiene una solicitud aprobada o entregada que se traslapa con el periodo.";
        }
    }

    record SolicitanteConPrestamoVencido(String solicitante) implements ErrorDominio {
        @Override
        public String mensaje() {
            return "El solicitante " + solicitante + " tiene un préstamo entregado vencido sin devolver.";
        }
    }

    record TransicionInvalida(String estadoActual, String accion) implements ErrorDominio {
        @Override
        public String mensaje() {
            return "No se permite la acción '" + accion + "' desde el estado " + estadoActual + ".";
        }
    }

    record EntregaFueraDePeriodo(String solicitudId) implements ErrorDominio {
        @Override
        public String mensaje() {
            return "La entrega de la solicitud " + solicitudId + " solo puede registrarse al inicio o durante el periodo aprobado.";
        }
    }

    record AccesoDenegado(String detalle) implements ErrorDominio {
        @Override
        public String mensaje() {
            return detalle;
        }
    }
}
