package ec.edu.upse.equipos.adapters.in;

import ec.edu.upse.equipos.ports.out.EquipoRepositoryPort;
import ec.edu.upse.equipos.ports.out.SolicitudRepositoryPort;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@EnableAutoConfiguration(exclude = {DataSourceAutoConfiguration.class, HibernateJpaAutoConfiguration.class})
class SeguridadIntegradaTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserDetailsService userDetailsService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private EquipoRepositoryPort equipoRepositoryPort;

    @MockitoBean
    private SolicitudRepositoryPort solicitudRepositoryPort;

    @Test
    void contrasenasSinteticas_estanHasheadasConBcrypt() {
        UserDetails solic1 = userDetailsService.loadUserByUsername("solic1");
        assertNotEquals("DemoSolic123!", solic1.getPassword());
        assertTrue(solic1.getPassword().startsWith("$2"));
        assertTrue(passwordEncoder.matches("DemoSolic123!", solic1.getPassword()));
    }

    @Test
    void anonimoRecibe401_yMutacionSinCsrfRecibe403() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                        .param("username", "solic1")
                        .param("password", "DemoSolic123!"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/auth/login")
                        .header("X-XSRF-TOKEN", "token-falso-invalido")
                        .param("username", "solic1")
                        .param("password", "DemoSolic123!"))
                .andExpect(status().isForbidden());
    }

    @Test
    void loginLogout_yRenovacionDeTokenCsrfFuncionanCorrectamente() throws Exception {
        MvcResult csrfInicialRes = mockMvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isOk())
                .andReturn();

        Cookie xsrfCookie1 = csrfInicialRes.getResponse().getCookie("XSRF-TOKEN");
        assertNotNull(xsrfCookie1);

        MvcResult loginRes = mockMvc.perform(post("/api/auth/login")
                        .cookie(xsrfCookie1)
                        .header("X-XSRF-TOKEN", xsrfCookie1.getValue())
                        .param("username", "solic1")
                        .param("password", "DemoSolic123!"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("solic1"))
                .andExpect(jsonPath("$.role").value("ROLE_SOLICITANTE"))
                .andReturn();

        MockHttpSession sessionAutenticada = (MockHttpSession) loginRes.getRequest().getSession(false);
        assertNotNull(sessionAutenticada);

        mockMvc.perform(get("/api/auth/me").session(sessionAutenticada))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("solic1"));

        MvcResult csrfPostLogin = mockMvc.perform(get("/api/auth/csrf").session(sessionAutenticada))
                .andExpect(status().isOk())
                .andReturn();
        Cookie xsrfCookie2 = csrfPostLogin.getResponse().getCookie("XSRF-TOKEN");
        assertNotNull(xsrfCookie2);

        mockMvc.perform(post("/api/auth/logout")
                        .session(sessionAutenticada)
                        .cookie(xsrfCookie2)
                        .header("X-XSRF-TOKEN", xsrfCookie2.getValue()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/auth/me").session(sessionAutenticada))
                .andExpect(status().isUnauthorized());
    }
}