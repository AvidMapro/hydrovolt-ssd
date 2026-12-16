package ec.edu.uce.hydrovolt.controller;

import ec.edu.uce.hydrovolt.model.Embalse;
import ec.edu.uce.hydrovolt.repository.EmbalseRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Sort;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class EmbalseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EmbalseRepository embalseRepository;

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminPuedeVerPanelEmbalsesYSeleccionarEmbalse() throws Exception {
        Embalse mazar = obtenerEmbalse("Mazar");

        mockMvc.perform(get("/embalses"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Mazar")))
                .andExpect(content().string(containsString("Amaluza")));

        mockMvc.perform(get("/embalses")
                        .param("embalseId", String.valueOf(mazar.getId()))
                        .param("page", "-1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Historial de lecturas")));

        // Embalse inexistente debe caer al primero disponible
        mockMvc.perform(get("/embalses").param("embalseId", "99999"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Mazar")));
    }

    @Test
    @WithMockUser(username = "jefe.planta", roles = "JEFE_PLANTA")
    void jefePlantaNoPuedeAccederAEmbalses() throws Exception {
        mockMvc.perform(get("/embalses"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminPuedeRegistrarLecturaManualYValidarErrores() throws Exception {
        Embalse mazar = obtenerEmbalse("Mazar");

        // Registro manual valido
        mockMvc.perform(post("/embalses/lecturas")
                        .with(csrf())
                        .param("embalseId", String.valueOf(mazar.getId()))
                        .param("fecha", "2026-12-12")
                        .param("cotaMsnm", "2132.50")
                        .param("caudalEntradaM3s", "100.00")
                        .param("caudalSalidaM3s", "200.00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/embalses?embalseId=" + mazar.getId()))
                .andExpect(flash().attributeExists("mensajeExito"));

        // Consultar el panel tras registrar para cubrir ultimasLecturas presente
        mockMvc.perform(get("/embalses")
                        .param("embalseId", String.valueOf(mazar.getId())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("2132.50")));

        // Error de validacion con embalseId nulo
        mockMvc.perform(post("/embalses/lecturas")
                        .with(csrf())
                        .param("fecha", "")
                        .param("cotaMsnm", "")
                        .param("caudalEntradaM3s", "-5")
                        .param("caudalSalidaM3s", "-1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/embalses"))
                .andExpect(flash().attributeExists("mensajeError"));

        // Error de negocio manejado por @ExceptionHandler (cota fuera de rango)
        mockMvc.perform(post("/embalses/lecturas")
                        .with(csrf())
                        .param("embalseId", String.valueOf(mazar.getId()))
                        .param("fecha", "2026-12-13")
                        .param("cotaMsnm", "2500.00")
                        .param("caudalEntradaM3s", "100.00")
                        .param("caudalSalidaM3s", "200.00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/embalses"))
                .andExpect(flash().attributeExists("mensajeError"));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminPuedeImportarCsvValidoYRechazarInvalido() throws Exception {
        Embalse mazar = obtenerEmbalse("Mazar");

        String csvValido = "fecha,cota_msnm,caudal_entrada_m3s,caudal_salida_m3s\n"
                + "2026-12-14,2132.50,100,200\n";

        MockMultipartFile archivoValido = new MockMultipartFile(
                "archivo", "mazar.csv", "text/csv",
                csvValido.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/embalses/" + mazar.getId() + "/importar-csv")
                        .file(archivoValido)
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/embalses?embalseId=" + mazar.getId()))
                .andExpect(flash().attributeExists("mensajeExito"));

        MockMultipartFile archivoInvalido = new MockMultipartFile(
                "archivo", "malo.txt", "text/plain",
                "invalido".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/embalses/" + mazar.getId() + "/importar-csv")
                        .file(archivoInvalido)
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/embalses"))
                .andExpect(flash().attributeExists("mensajeError"));
    }

    private Embalse obtenerEmbalse(String nombre) {
        return embalseRepository.findAll(Sort.by(Sort.Direction.ASC, "nombre")).stream()
                .filter(e -> nombre.equalsIgnoreCase(e.getNombre()))
                .findFirst()
                .orElseThrow();
    }
}
