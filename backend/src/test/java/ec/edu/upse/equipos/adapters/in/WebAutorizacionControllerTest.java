package ec.edu.upse.equipos.adapters.in;

import ec.edu.upse.equipos.adapters.config.SecurityConfig;
import ec.edu.upse.equipos.adapters.in.web.EquipoController;
import ec.edu.upse.equipos.adapters.in.web.GlobalExceptionHandler;
import ec.edu.upse.equipos.adapters.in.web.SolicitudController;
import ec.edu.upse.equipos.application.GestionCatalogoService;
import ec.edu.upse.equipos.application.GestionSolicitudesService;
import ec.edu.upse.equipos.application.OperacionRechazadaException;
import ec.edu.upse.equipos.domain.model.Periodo;
import ec.edu.upse.equipos.domain.model.Solicitud;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {EquipoController.class, SolicitudController.class})
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@ActiveProfiles("test")
@EnableAutoConfiguration(exclude = {
        DataSourceAutoConfiguration.class,
        HibernateJpaAutoConfiguration.class,
        JpaRepositoriesAutoConfiguration.class
})
class WebAutorizacionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GestionCatalogoService catalogoService;

    @MockitoBean
    private GestionSolicitudesService solicitudesService;

    @Test
    void accesoAnonimo_recibe401() throws Exception {
        mockMvc.perform(get("/api/equipos"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/solicitudes"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "solic1", roles = "SOLICITANTE")
    void solicitante_noPuedeAdministrarCatalogoNiAprobar_recibe403() throws Exception {
        mockMvc.perform(post("/api/equipos")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":\"EQ-99\",\"nombre\":\"Switch\",\"operativo\":true}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/solicitudes/SOL-1/aprobar").with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "solic2", roles = "SOLICITANTE")
    void solicitante_noPuedeConsultarSolicitudAjena_recibe403() throws Exception {
        when(solicitudesService.consultarPorIdSegunPerfil("SOL-1", "solic2", false))
                .thenThrow(new OperacionRechazadaException(403, "No tiene permiso para consultar solicitudes de otro solicitante."));

        mockMvc.perform(get("/api/solicitudes/SOL-1"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "solic1", roles = "SOLICITANTE")
    void servidorDerivaPropietarioDeSesion_ignorandoUserIdManipuladoEnBody() throws Exception {
        LocalDateTime t0 = LocalDateTime.of(2026, 12, 15, 10, 0);
        LocalDateTime t1 = LocalDateTime.of(2026, 12, 15, 12, 0);
        Solicitud creada = Solicitud.nueva("SOL-77", "EQ-LAP-01", "solic1", new Periodo(t0, t1), "Práctica", t0);

        when(solicitudesService.crearSolicitud(eq("EQ-LAP-01"), eq("solic1"), any(), any(), eq("Práctica")))
                .thenReturn(creada);

        mockMvc.perform(post("/api/solicitudes")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"equipoId\":\"EQ-LAP-01\",\"userId\":\"otroUsuario\",\"inicio\":\"2026-12-15T10:00:00\",\"fin\":\"2026-12-15T12:00:00\",\"motivo\":\"Práctica\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.solicitanteUsername").value("solic1"));
    }
}