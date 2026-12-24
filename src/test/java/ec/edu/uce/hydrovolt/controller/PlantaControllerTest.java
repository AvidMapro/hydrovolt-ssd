package ec.edu.uce.hydrovolt.controller;

import ec.edu.uce.hydrovolt.model.Area;
import ec.edu.uce.hydrovolt.model.Planta;
import ec.edu.uce.hydrovolt.model.enums.PrioridadArea;
import ec.edu.uce.hydrovolt.repository.AreaRepository;
import ec.edu.uce.hydrovolt.repository.PlantaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PlantaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PlantaRepository plantaRepository;

    @Autowired
    private AreaRepository areaRepository;

    @Test
    void usuarioNoAutenticadoRedirigeALogin() throws Exception {
        mockMvc.perform(get("/planta"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @WithMockUser(username = "jefe.planta", roles = "JEFE_PLANTA")
    void jefePlantaPuedeVerConfiguracionConResumenPorPrioridad() throws Exception {
        mockMvc.perform(get("/planta"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Lácteos del Pichincha")))
                .andExpect(content().string(containsString("1799999999001")))
                .andExpect(content().string(containsString("70.00 kW")))
                .andExpect(content().string(containsString("50.00 kW")))
                .andExpect(content().string(containsString("40.00 kW")))
                .andExpect(content().string(containsString("20.00 kW")))
                .andExpect(content().string(containsString("180.00 kW")))
                .andExpect(content().string(containsString("Tanques de enfriamiento de leche cruda")));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminPuedeActualizarPlantaYValidarErrores() throws Exception {
        Planta planta = plantaRepository.findFirstByOrderByIdAsc().orElseThrow();

        mockMvc.perform(post("/planta/" + planta.getId())
                        .with(csrf())
                        .param("nombre", planta.getNombre())
                        .param("ruc", planta.getRuc())
                        .param("capacidadTanqueGal", "320.00")
                        .param("dieselActualGal", "50.00")
                        .param("generadorId", String.valueOf(planta.getGenerador().getId()))
                        .param("upsId", String.valueOf(planta.getUps().getId())))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/planta"))
                .andExpect(flash().attributeExists("mensajeExito"));

        // Verificar alerta de diesel bajo (< 20%) renderizada
        mockMvc.perform(get("/planta"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Nivel crítico de combustible")));

        // Error de Bean Validation (RUC invalido)
        mockMvc.perform(post("/planta/" + planta.getId())
                        .with(csrf())
                        .param("nombre", planta.getNombre())
                        .param("ruc", "123")
                        .param("capacidadTanqueGal", "300.00")
                        .param("dieselActualGal", "120.00")
                        .param("generadorId", String.valueOf(planta.getGenerador().getId())))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/planta"))
                .andExpect(flash().attributeExists("mensajeError"));

        // Error de negocio: dieselActual > capacidadTanque
        mockMvc.perform(post("/planta/" + planta.getId())
                        .with(csrf())
                        .param("nombre", planta.getNombre())
                        .param("ruc", planta.getRuc())
                        .param("capacidadTanqueGal", "100.00")
                        .param("dieselActualGal", "150.00")
                        .param("generadorId", String.valueOf(planta.getGenerador().getId())))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/planta"))
                .andExpect(flash().attributeExists("mensajeError"));
    }

    @Test
    @WithMockUser(username = "jefe.planta", roles = "JEFE_PLANTA")
    void crudAreasEstadoYProteccionUltimaP1() throws Exception {
        Planta planta = plantaRepository.findFirstByOrderByIdAsc().orElseThrow();

        // Alta valida de area P4
        mockMvc.perform(post("/planta/areas")
                        .with(csrf())
                        .param("plantaId", String.valueOf(planta.getId()))
                        .param("nombre", "Taller de mantenimiento")
                        .param("consumoKw", "10.00")
                        .param("prioridad", "P4")
                        .param("esCadenaFrio", "false"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/planta"))
                .andExpect(flash().attributeExists("mensajeExito"));

        Area creada = areaRepository.findByPlantaIdOrderByPrioridadAscNombreAsc(planta.getId()).stream()
                .filter(a -> "Taller de mantenimiento".equals(a.getNombre()))
                .findFirst()
                .orElseThrow();

        // Desactivar y reactivar area P4
        mockMvc.perform(post("/planta/areas/" + creada.getId() + "/estado")
                        .with(csrf())
                        .param("activo", "false"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/planta"))
                .andExpect(flash().attributeExists("mensajeExito"));

        mockMvc.perform(post("/planta/areas/" + creada.getId() + "/estado")
                        .with(csrf())
                        .param("activo", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/planta"))
                .andExpect(flash().attributeExists("mensajeExito"));

        // Actualizacion valida
        mockMvc.perform(post("/planta/areas/" + creada.getId())
                        .with(csrf())
                        .param("plantaId", String.valueOf(planta.getId()))
                        .param("nombre", "Taller de mantenimiento general")
                        .param("consumoKw", "12.50")
                        .param("prioridad", "P3")
                        .param("esCadenaFrio", "false"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/planta"))
                .andExpect(flash().attributeExists("mensajeExito"));

        // Eliminacion valida
        mockMvc.perform(post("/planta/areas/" + creada.getId() + "/eliminar")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/planta"))
                .andExpect(flash().attributeExists("mensajeExito"));

        // Error Bean Validation: potencia = 0 rechazada
        mockMvc.perform(post("/planta/areas")
                        .with(csrf())
                        .param("plantaId", String.valueOf(planta.getId()))
                        .param("nombre", "Area sin potencia")
                        .param("consumoKw", "0.00")
                        .param("prioridad", "P4"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/planta"))
                .andExpect(flash().attributeExists("mensajeError"));

        mockMvc.perform(post("/planta/areas/1")
                        .with(csrf())
                        .param("plantaId", String.valueOf(planta.getId()))
                        .param("nombre", "")
                        .param("consumoKw", "10")
                        .param("prioridad", "P4"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/planta"))
                .andExpect(flash().attributeExists("mensajeError"));

        // Bloqueo obligatorio al desactivar la última área P1 activa
        List<Area> areasP1 = areaRepository.findByPlantaIdAndPrioridadAndActivoTrue(
                planta.getId(), PrioridadArea.P1);
        for (int i = 0; i < areasP1.size() - 1; i++) {
            mockMvc.perform(post("/planta/areas/" + areasP1.get(i).getId() + "/estado")
                            .with(csrf())
                            .param("activo", "false"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(flash().attributeExists("mensajeExito"));
        }
        Area ultimaP1 = areasP1.getLast();
        mockMvc.perform(post("/planta/areas/" + ultimaP1.getId() + "/estado")
                        .with(csrf())
                        .param("activo", "false"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/planta"))
                .andExpect(flash().attributeExists("mensajeError"));

        // Error ResourceNotFound al eliminar inexistente
        mockMvc.perform(post("/planta/areas/99999/eliminar")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/planta"))
                .andExpect(flash().attributeExists("mensajeError"));
    }
}
