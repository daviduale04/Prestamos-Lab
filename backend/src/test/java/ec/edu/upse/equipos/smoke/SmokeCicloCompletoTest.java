package ec.edu.upse.equipos.smoke;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import ec.edu.upse.equipos.ports.out.RelojPort;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@ActiveProfiles("test")
class SmokeCicloCompletoTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    static LocalDateTime relojSimulado = LocalDateTime.of(2026, 12, 20, 8, 0);

    @TestConfiguration
    static class RelojTestConfig {
        @Bean
        @Primary
        RelojPort testRelojPort() {
            return () -> relojSimulado;
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void healthYCicloCompletoReservaAprobacionEntregaDevolucionEnPostgres() throws Exception {
        // 1. Verificar GET /api/health contra PostgreSQL
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.database").value("CONNECTED"));

        // 2. Login como LABORATORISTA para registrar una unidad
        MockHttpSession labSession = iniciarSesion("lab1", "DemoLab123!");
        Cookie csrfLab = obtenerCsrf(labSession);

        mockMvc.perform(post("/api/equipos")
                        .session(labSession)
                        .cookie(csrfLab)
                        .header("X-XSRF-TOKEN", csrfLab.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"EQ-SMOKE-01\",\"nombre\":\"Laptop Smoke Test\",\"descripcion\":\"i7\",\"operativo\":true}"))
                .andExpect(status().isCreated());

        // 3. Login como SOLICITANTE para crear la reserva
        MockHttpSession solicSession = iniciarSesion("solic1", "DemoSolic123!");
        Cookie csrfSolic = obtenerCsrf(solicSession);

        MvcResult crearRes = mockMvc.perform(post("/api/solicitudes")
                        .session(solicSession)
                        .cookie(csrfSolic)
                        .header("X-XSRF-TOKEN", csrfSolic.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"equipoId\":\"EQ-SMOKE-01\",\"inicio\":\"2026-12-20T09:00:00\",\"fin\":\"2026-12-20T11:00:00\",\"motivo\":\"Prueba integrada\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("PENDIENTE"))
                .andReturn();

        JsonNode solJson = objectMapper.readTree(crearRes.getResponse().getContentAsString());
        String solicitudId = solJson.get("id").asText();

        // 4. LABORATORISTA aprueba
        csrfLab = obtenerCsrf(labSession);
        mockMvc.perform(post("/api/solicitudes/" + solicitudId + "/aprobar")
                        .session(labSession)
                        .cookie(csrfLab)
                        .header("X-XSRF-TOKEN", csrfLab.getValue()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("APROBADA"));

        // 5. Avanzar reloj al periodo aprobado y registrar entrega
        relojSimulado = LocalDateTime.of(2026, 12, 20, 9, 5);
        csrfLab = obtenerCsrf(labSession);
        mockMvc.perform(post("/api/solicitudes/" + solicitudId + "/entregar")
                        .session(labSession)
                        .cookie(csrfLab)
                        .header("X-XSRF-TOKEN", csrfLab.getValue()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ENTREGADA"));

        // 6. Registrar devolución
        relojSimulado = LocalDateTime.of(2026, 12, 20, 10, 55);
        csrfLab = obtenerCsrf(labSession);
        mockMvc.perform(post("/api/solicitudes/" + solicitudId + "/devolver")
                        .session(labSession)
                        .cookie(csrfLab)
                        .header("X-XSRF-TOKEN", csrfLab.getValue()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("DEVUELTA"));
    }

    private MockHttpSession iniciarSesion(String user, String pass) throws Exception {
        MvcResult csrfRes = mockMvc.perform(get("/api/auth/csrf")).andReturn();
        Cookie xsrf = csrfRes.getResponse().getCookie("XSRF-TOKEN");
        MvcResult loginRes = mockMvc.perform(post("/api/auth/login")
                        .cookie(xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue())
                        .param("username", user)
                        .param("password", pass))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) loginRes.getRequest().getSession(false);
    }

    private Cookie obtenerCsrf(MockHttpSession session) throws Exception {
        MvcResult res = mockMvc.perform(get("/api/auth/csrf").session(session)).andReturn();
        return res.getResponse().getCookie("XSRF-TOKEN");
    }
}