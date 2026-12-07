package ec.edu.uce.hydrovolt.controller;

import ec.edu.uce.hydrovolt.model.Generador;
import ec.edu.uce.hydrovolt.repository.GeneradorRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CatalogoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private GeneradorRepository generadorRepository;

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminPuedeVerVistaCatalogoConSemillas() throws Exception {
        mockMvc.perform(get("/admin/catalogo"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Caterpillar")))
                .andExpect(content().string(containsString("Smart-UPS SRT")));
    }

    @Test
    @WithMockUser(username = "jefe.planta", roles = "JEFE_PLANTA")
    void jefePlantaNoPuedeAccederAAdminCatalogo() throws Exception {
        mockMvc.perform(get("/admin/catalogo"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminRegistraGeneradorYBloqueaEliminacionDeCaterpillarC9EnUso() throws Exception {
        mockMvc.perform(post("/admin/catalogo/generadores")
                        .with(csrf())
                        .param("marca", "Kohler")
                        .param("modelo", "KD200")
                        .param("potenciaKw", "200.00")
                        .param("consumoGalKwh50", "0.0790")
                        .param("consumoGalKwh75", "0.0740")
                        .param("consumoGalKwh100", "0.0710"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/catalogo"))
                .andExpect(flash().attributeExists("successMessage"));

        Generador c9 = generadorRepository.findAllByOrderByMarcaAscModeloAsc().stream()
                .filter(g -> "Caterpillar".equalsIgnoreCase(g.getMarca()) && "C9".equalsIgnoreCase(g.getModelo()))
                .findFirst()
                .orElseThrow();

        mockMvc.perform(post("/admin/catalogo/generadores/" + c9.getId() + "/eliminar")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/catalogo"))
                .andExpect(flash().attributeExists("errorMessage"));
    }
}
