package ec.edu.upse.equipos.domain;

import ec.edu.upse.equipos.domain.error.ErrorDominio;
import ec.edu.upse.equipos.domain.model.*;
import ec.edu.upse.equipos.domain.rules.ReglasPrestamo;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReglasPrestamoTest {

    private final Equipo laptopOperativa = new Equipo("EQ-01", "Laptop Dell Latitude", "Core i7 16GB", true);
    private final Equipo proyectorDanado = new Equipo("EQ-02", "Proyector Epson", "Lámpara quemada", false);

    private final LocalDateTime t0 = LocalDateTime.of(2026, 12, 10, 8, 0);
    private final LocalDateTime t1 = LocalDateTime.of(2026, 12, 10, 10, 0);
    private final LocalDateTime t2 = LocalDateTime.of(2026, 12, 10, 12, 0);
    private final LocalDateTime t3 = LocalDateTime.of(2026, 12, 10, 14, 0);

    @Test
    void periodo_rechazaInicioIgualOPosteriorAFin() {
        assertThrows(IllegalArgumentException.class, () -> new Periodo(t1, t1));
        assertThrows(IllegalArgumentException.class, () -> new Periodo(t2, t1));
    }

    @Test
    void periodosContiguos_finIgualAInicio_noSeTraslapan() {
        Periodo p1 = new Periodo(t0, t1); // 08:00 - 10:00
        Periodo p2 = new Periodo(t1, t2); // 10:00 - 12:00

        assertFalse(p1.seTraslapaCon(p2));
        assertFalse(p2.seTraslapaCon(p1));

        Solicitud aprobadaPrevia = Solicitud.nueva("SOL-1", "EQ-01", "solic1", p1, "Clase", t0).aprobar(t0);
        assertTrue(ReglasPrestamo.estaUnidadDisponible(laptopOperativa, p2, List.of(aprobadaPrevia)));
    }

    @Test
    void periodosTraslapados_bloqueanDisponibilidadSiEstaAprobadaOEntregada() {
        Periodo p1 = new Periodo(t0, t2); // 08:00 - 12:00
        Periodo pSolapado = new Periodo(t1, t3); // 10:00 - 14:00

        Solicitud pendiente = Solicitud.nueva("SOL-1", "EQ-01", "solic1", p1, "Lab", t0);
        assertTrue(ReglasPrestamo.estaUnidadDisponible(laptopOperativa, pSolapado, List.of(pendiente)));

        Solicitud aprobada = pendiente.aprobar(t0);
        assertFalse(ReglasPrestamo.estaUnidadDisponible(laptopOperativa, pSolapado, List.of(aprobada)));

        Solicitud entregada = aprobada.entregar(t0);
        assertFalse(ReglasPrestamo.estaUnidadDisponible(laptopOperativa, pSolapado, List.of(entregada)));

        Solicitud devuelta = entregada.devolver(t2);
        assertTrue(ReglasPrestamo.estaUnidadDisponible(laptopOperativa, pSolapado, List.of(devuelta)));
    }

    @Test
    void equipoFueraDeServicio_rechazaCreacionYEntrega() {
        Periodo p = new Periodo(t1, t2);
        var resCrear = ReglasPrestamo.crearSolicitud(
                "SOL-1", proyectorDanado, "solic1", p, "Exposición", List.of(), List.of(), t0
        );
        assertInstanceOf(Resultado.Err.class, resCrear);
        assertInstanceOf(ErrorDominio.EquipoFueraDeServicio.class, ((Resultado.Err<?, ErrorDominio>) resCrear).error());

        Solicitud aprobadaAntesDeDano = Solicitud.nueva("SOL-2", "EQ-02", "solic1", p, "Expo", t0).aprobar(t0);
        var resEntregar = ReglasPrestamo.registrarEntrega(aprobadaAntesDeDano, proyectorDanado, t1);
        assertInstanceOf(Resultado.Err.class, resEntregar);
        assertInstanceOf(ErrorDominio.EquipoFueraDeServicio.class, ((Resultado.Err<?, ErrorDominio>) resEntregar).error());
    }

    @Test
    void prestamoVencidoNoDevuelto_bloqueaNuevasSolicitudesYSeDesbloqueaAlDevolver() {
        Periodo pVencido = new Periodo(t0, t1); // Terminaba a las 10:00
        Solicitud entregadaVencida = Solicitud.nueva("SOL-1", "EQ-01", "solic1", pVencido, "Práctica", t0)
                .aprobar(t0)
                .entregar(t0);

        LocalDateTime ahoraVencido = LocalDateTime.of(2026, 12, 10, 10, 1);
        Periodo nuevoPeriodo = new Periodo(t2, t3);

        var resBloqueado = ReglasPrestamo.crearSolicitud(
                "SOL-2", laptopOperativa, "solic1", nuevoPeriodo, "Otra práctica",
                List.of(entregadaVencida), List.of(), ahoraVencido
        );
        assertInstanceOf(Resultado.Err.class, resBloqueado);
        assertInstanceOf(ErrorDominio.SolicitanteConPrestamoVencido.class,
                ((Resultado.Err<?, ErrorDominio>) resBloqueado).error());

        // Al devolverla, se elimina el bloqueo
        Solicitud devuelta = ((Resultado.Ok<Solicitud, ErrorDominio>)
                ReglasPrestamo.registrarDevolucion(entregadaVencida, ahoraVencido)).valor();

        var resDesbloqueado = ReglasPrestamo.crearSolicitud(
                "SOL-2", laptopOperativa, "solic1", nuevoPeriodo, "Otra práctica",
                List.of(devuelta), List.of(), ahoraVencido
        );
        assertTrue(resDesbloqueado.esOk());
    }

    @Test
    void cicloCompletoYTransicionesInvalidas() {
        Periodo p = new Periodo(t1, t2);
        Solicitud pendiente = Solicitud.nueva("SOL-1", "EQ-01", "solic1", p, "Proyecto", t0);

        // No se puede entregar sin aprobar
        assertInstanceOf(Resultado.Err.class, ReglasPrestamo.registrarEntrega(pendiente, laptopOperativa, t1));

        // Aprobar -> Entregar -> Devolver
        Solicitud aprobada = ((Resultado.Ok<Solicitud, ErrorDominio>)
                ReglasPrestamo.aprobar(pendiente, laptopOperativa, List.of(), List.of(), t0)).valor();
        assertEquals(EstadoSolicitud.APROBADA, aprobada.estado());

        Solicitud entregada = ((Resultado.Ok<Solicitud, ErrorDominio>)
                ReglasPrestamo.registrarEntrega(aprobada, laptopOperativa, t1)).valor();
        assertEquals(EstadoSolicitud.ENTREGADA, entregada.estado());

        // Ya entregada no se puede cancelar
        assertInstanceOf(Resultado.Err.class, ReglasPrestamo.cancelar(entregada, "solic1", t1));

        Solicitud devuelta = ((Resultado.Ok<Solicitud, ErrorDominio>)
                ReglasPrestamo.registrarDevolucion(entregada, t2)).valor();
        assertEquals(EstadoSolicitud.DEVUELTA, devuelta.estado());
        assertEquals(t2, devuelta.devueltaEn());
    }

    @Test
    void cancelacion_soloPermitidaAlPropietarioEnPendienteOAprobada() {
        Periodo p = new Periodo(t1, t2);
        Solicitud pendiente = Solicitud.nueva("SOL-1", "EQ-01", "solic1", p, "Proyecto", t0);

        // Otro solicitante no puede cancelar
        var resAjeno = ReglasPrestamo.cancelar(pendiente, "solic2", t0);
        assertInstanceOf(Resultado.Err.class, resAjeno);
        assertInstanceOf(ErrorDominio.AccesoDenegado.class, ((Resultado.Err<?, ErrorDominio>) resAjeno).error());

        // El propietario sí puede cancelar
        var resPropio = ReglasPrestamo.cancelar(pendiente, "solic1", t0);
        assertTrue(resPropio.esOk());
    }
}
