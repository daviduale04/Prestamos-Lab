package ec.edu.upse.equipos.application;

import ec.edu.upse.equipos.domain.model.Equipo;
import ec.edu.upse.equipos.domain.model.EstadoSolicitud;
import ec.edu.upse.equipos.domain.model.Solicitud;
import ec.edu.upse.equipos.ports.out.EquipoRepositoryPort;
import ec.edu.upse.equipos.ports.out.SolicitudRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class CasosUsoPrestamoTest {

    private LocalDateTime relojActual;
    private GestionCatalogoService catalogoService;
    private GestionSolicitudesService solicitudesService;

    @BeforeEach
    void setUp() {
        relojActual = LocalDateTime.of(2026, 12, 11, 9, 0);
        EquipoRepositoryPort fakeEquipoRepo = new FakeEquipoRepository();
        SolicitudRepositoryPort fakeSolicitudRepo = new FakeSolicitudRepository();

        catalogoService = new GestionCatalogoService(fakeEquipoRepo, fakeSolicitudRepo);
        solicitudesService = new GestionSolicitudesService(fakeEquipoRepo, fakeSolicitudRepo, () -> relojActual);

        catalogoService.registrarUnidad("LAP-01", "Laptop Lenovo ThinkPad", "Ryzen 7", true);
    }

    @Test
    void flujoCompleto_reservaAprobacionEntregaYDevolucion() {
        LocalDateTime inicio = LocalDateTime.of(2026, 12, 11, 10, 0);
        LocalDateTime fin = LocalDateTime.of(2026, 12, 11, 12, 0);

        Solicitud creada = solicitudesService.crearSolicitud("LAP-01", "solic1", inicio, fin, "Práctica Redes");
        assertEquals(EstadoSolicitud.PENDIENTE, creada.estado());

        Solicitud aprobada = solicitudesService.aprobar(creada.id());
        assertEquals(EstadoSolicitud.APROBADA, aprobada.estado());
        assertFalse(catalogoService.consultarDisponibilidad("LAP-01", inicio, fin));

        relojActual = inicio;
        Solicitud entregada = solicitudesService.registrarEntrega(creada.id());
        assertEquals(EstadoSolicitud.ENTREGADA, entregada.estado());

        relojActual = fin;
        Solicitud devuelta = solicitudesService.registrarDevolucion(creada.id());
        assertEquals(EstadoSolicitud.DEVUELTA, devuelta.estado());
        assertTrue(catalogoService.consultarDisponibilidad("LAP-01", inicio, fin));
    }

    @Test
    void aislamientoDePropiedad_solicitanteNoConsultaNiCancelaSolicitudAjena() {
        LocalDateTime inicio = LocalDateTime.of(2026, 12, 11, 14, 0);
        LocalDateTime fin = LocalDateTime.of(2026, 12, 11, 16, 0);

        Solicitud sol1 = solicitudesService.crearSolicitud("LAP-01", "solic1", inicio, fin, "Lab");

        OperacionRechazadaException exConsulta = assertThrows(
                OperacionRechazadaException.class,
                () -> solicitudesService.consultarPorIdSegunPerfil(sol1.id(), "solic2", false)
        );
        assertEquals(403, exConsulta.getCodigoHttp());

        OperacionRechazadaException exCancelacion = assertThrows(
                OperacionRechazadaException.class,
                () -> solicitudesService.cancelar(sol1.id(), "solic2")
        );
        assertEquals(403, exCancelacion.getCodigoHttp());
    }

    static class FakeEquipoRepository implements EquipoRepositoryPort {
        private final Map<String, Equipo> store = new LinkedHashMap<>();

        @Override public Equipo guardar(Equipo equipo) { store.put(equipo.id(), equipo); return equipo; }
        @Override public Optional<Equipo> buscarPorId(String id) { return Optional.ofNullable(store.get(id)); }
        @Override public List<Equipo> listarTodos() { return new ArrayList<>(store.values()); }
    }

    static class FakeSolicitudRepository implements SolicitudRepositoryPort {
        private final Map<String, Solicitud> store = new LinkedHashMap<>();

        @Override public Solicitud guardar(Solicitud solicitud) { store.put(solicitud.id(), solicitud); return solicitud; }
        @Override public Optional<Solicitud> buscarPorId(String id) { return Optional.ofNullable(store.get(id)); }
        @Override public List<Solicitud> listarPorSolicitante(String u) {
            return store.values().stream().filter(s -> s.solicitanteUsername().equals(u)).toList();
        }
        @Override public List<Solicitud> listarPorEquipo(String e) {
            return store.values().stream().filter(s -> s.equipoId().equals(e)).toList();
        }
        @Override public List<Solicitud> listarTodas() { return new ArrayList<>(store.values()); }
    }
}