package ec.edu.upse.equipos.adapters.out;

import ec.edu.upse.equipos.adapters.out.persistence.JpaEquipoRepositoryAdapter;
import ec.edu.upse.equipos.adapters.out.persistence.JpaSolicitudRepositoryAdapter;
import ec.edu.upse.equipos.domain.model.Equipo;
import ec.edu.upse.equipos.domain.model.EstadoSolicitud;
import ec.edu.upse.equipos.domain.model.Periodo;
import ec.edu.upse.equipos.domain.model.Solicitud;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@Testcontainers
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({JpaEquipoRepositoryAdapter.class, JpaSolicitudRepositoryAdapter.class})
class PersistenciaPostgresIntegracionTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private JpaEquipoRepositoryAdapter equipoAdapter;

    @Autowired
    private JpaSolicitudRepositoryAdapter solicitudAdapter;

    @Autowired
    private EntityManager entityManager;

    @Test
    void persisteYRecuperaEquipoYSolicitudConHistorialEnPostgresReal() {
        Equipo eq = new Equipo("EQ-PG-01", "Router Cisco ISR", "Lab Telecom", true);
        equipoAdapter.guardar(eq);

        LocalDateTime t0 = LocalDateTime.of(2026, 12, 12, 8, 0);
        LocalDateTime t1 = LocalDateTime.of(2026, 12, 12, 10, 0);
        Solicitud sol = Solicitud.nueva("SOL-PG-01", "EQ-PG-01", "solic1", new Periodo(t0, t1), "Práctica VLAN", t0)
                .aprobar(t0.plusMinutes(5));
        solicitudAdapter.guardar(sol);

        entityManager.flush();
        entityManager.clear();

        Equipo eqRecuperado = equipoAdapter.buscarPorId("EQ-PG-01").orElseThrow();
        assertEquals("Router Cisco ISR", eqRecuperado.nombre());
        assertTrue(eqRecuperado.operativo());

        Solicitud solRecuperada = solicitudAdapter.buscarPorId("SOL-PG-01").orElseThrow();
        assertEquals(EstadoSolicitud.APROBADA, solRecuperada.estado());
        assertEquals(t0.plusMinutes(5), solRecuperada.resueltaEn());
    }
}