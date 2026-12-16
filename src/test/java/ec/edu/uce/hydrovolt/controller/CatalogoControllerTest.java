package ec.edu.uce.hydrovolt.controller;

import ec.edu.uce.hydrovolt.model.Generador;
import ec.edu.uce.hydrovolt.model.Ups;
import ec.edu.uce.hydrovolt.repository.GeneradorRepository;
import ec.edu.uce.hydrovolt.repository.UpsRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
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

    @Autowired
    private UpsRepository upsRepository;

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminPuedeVerVistaCatalogoConSemillasSinKpiFantasma() throws Exception {
        mockMvc.perform(get("/admin/catalogo"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Caterpillar")))
                .andExpect(content().string(containsString("Smart-UPS SRT")))
                .andExpect(content().string(not(containsString("kpi-card"))));
    }

    @Test
    @WithMockUser(username = "jefe.planta", roles = "JEFE_PLANTA")
    void jefePlantaNoPuedeAccederAAdminCatalogo() throws Exception {
        mockMvc.perform(get("/admin/catalogo"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminCrudGeneradorYValidaciones() throws Exception {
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

        Generador creado = generadorRepository.findAllByOrderByMarcaAscModeloAsc().stream()
                .filter(g -> "Kohler".equalsIgnoreCase(g.getMarca()))
                .findFirst()
                .orElseThrow();

        mockMvc.perform(post("/admin/catalogo/generadores/" + creado.getId())
                        .with(csrf())
                        .param("marca", "Kohler")
                        .param("modelo", "KD220")
                        .param("potenciaKw", "220.00")
                        .param("consumoGalKwh50", "0.0780")
                        .param("consumoGalKwh75", "0.0730")
                        .param("consumoGalKwh100", "0.0700"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/catalogo"))
                .andExpect(flash().attributeExists("successMessage"));

        mockMvc.perform(post("/admin/catalogo/generadores/" + creado.getId() + "/eliminar")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/catalogo"))
                .andExpect(flash().attributeExists("successMessage"));

        // Validación fallida en alta y edición de generador
        mockMvc.perform(post("/admin/catalogo/generadores")
                        .with(csrf())
                        .param("marca", "Kohler")
                        .param("modelo", "BAD")
                        .param("potenciaKw", "0")
                        .param("consumoGalKwh50", "0.0100")
                        .param("consumoGalKwh75", "0.0700")
                        .param("consumoGalKwh100", "0.0700"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/catalogo"))
                .andExpect(flash().attributeExists("errorMessage"));

        Generador c9 = generadorRepository.findAllByOrderByMarcaAscModeloAsc().stream()
                .filter(g -> "Caterpillar".equalsIgnoreCase(g.getMarca()) && "C9".equalsIgnoreCase(g.getModelo()))
                .findFirst()
                .orElseThrow();

        mockMvc.perform(post("/admin/catalogo/generadores/" + c9.getId())
                        .with(csrf())
                        .param("marca", "")
                        .param("modelo", "C9")
                        .param("potenciaKw", "250.00")
                        .param("consumoGalKwh50", "0.0780")
                        .param("consumoGalKwh75", "0.0720")
                        .param("consumoGalKwh100", "0.0700"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/catalogo"))
                .andExpect(flash().attributeExists("errorMessage"));

        mockMvc.perform(post("/admin/catalogo/generadores/" + c9.getId() + "/eliminar")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/catalogo"))
                .andExpect(flash().attributeExists("errorMessage"));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminCrudUpsYValidaciones() throws Exception {
        mockMvc.perform(post("/admin/catalogo/ups")
                        .with(csrf())
                        .param("marca", "Vertiv")
                        .param("modelo", "Liebert GXT5")
                        .param("capacidadWh", "8000.00")
                        .param("eficiencia", "0.93"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/catalogo"))
                .andExpect(flash().attributeExists("successMessage"));

        Ups creada = upsRepository.findAllByOrderByMarcaAscModeloAsc().stream()
                .filter(u -> "Vertiv".equalsIgnoreCase(u.getMarca()))
                .findFirst()
                .orElseThrow();

        mockMvc.perform(post("/admin/catalogo/ups/" + creada.getId())
                        .with(csrf())
                        .param("marca", "Vertiv")
                        .param("modelo", "Liebert GXT5-10K")
                        .param("capacidadWh", "10000.00")
                        .param("eficiencia", "0.95"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/catalogo"))
                .andExpect(flash().attributeExists("successMessage"));

        mockMvc.perform(post("/admin/catalogo/ups/" + creada.getId() + "/eliminar")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/catalogo"))
                .andExpect(flash().attributeExists("successMessage"));

        // Validación fallida en alta y edición de UPS
        mockMvc.perform(post("/admin/catalogo/ups")
                        .with(csrf())
                        .param("marca", "Vertiv")
                        .param("modelo", "BAD")
                        .param("capacidadWh", "0")
                        .param("eficiencia", "0.10"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/catalogo"))
                .andExpect(flash().attributeExists("errorMessage"));

        mockMvc.perform(post("/admin/catalogo/ups/9999")
                        .with(csrf())
                        .param("marca", "Vertiv")
                        .param("modelo", "BAD")
                        .param("capacidadWh", "5000")
                        .param("eficiencia", "1.50"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/catalogo"))
                .andExpect(flash().attributeExists("errorMessage"));

        // Recurso inexistente maneja ResourceNotFoundException
        mockMvc.perform(post("/admin/catalogo/ups/9999/eliminar")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/catalogo"))
                .andExpect(flash().attributeExists("errorMessage"));
    }
}
