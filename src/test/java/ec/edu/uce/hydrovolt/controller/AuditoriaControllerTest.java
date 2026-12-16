package ec.edu.uce.hydrovolt.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuditoriaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminPuedeVerVistaAuditoriaYNormalizarPaginasNegativas() throws Exception {
        mockMvc.perform(get("/auditoria")
                        .param("page", "-1")
                        .param("pageAccesos", "-2"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Auditoría y seguridad")))
                .andExpect(content().string(containsString("Registro de accesos")));

        mockMvc.perform(get("/admin/auditoria"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Auditoría de operaciones")));
    }

    @Test
    @WithMockUser(username = "jefe.planta", roles = "JEFE_PLANTA")
    void jefePlantaNoPuedeAccederAAuditoria() throws Exception {
        mockMvc.perform(get("/auditoria"))
                .andExpect(status().isForbidden());
    }
}
