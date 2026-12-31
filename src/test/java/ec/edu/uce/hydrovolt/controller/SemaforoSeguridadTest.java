package ec.edu.uce.hydrovolt.controller;

import ec.edu.uce.hydrovolt.dto.embalse.PronosticoLluviaDto;
import ec.edu.uce.hydrovolt.repository.AuditoriaRepository;
import ec.edu.uce.hydrovolt.service.OpenMeteoClient;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SemaforoSeguridadTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private AuditoriaRepository auditoriaRepository;

    @MockBean
    private OpenMeteoClient openMeteoClient;

    @ParameterizedTest
    @ValueSource(strings = {
            "/planta/semaforo",
            "/admin/semaforo"
    })
    void usuarioAnonimoDebeIniciarSesion(String ruta)
            throws Exception {

        mvc.perform(get(ruta))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "JEFE_PLANTA"})
    void rolesAutorizadosPuedenConsultar(String rol)
            throws Exception {

        mvc.perform(get("/planta/semaforo")
                        .with(user("operador").roles(rol)))
                .andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"TECNICO", "CONSULTA"})
    void otrosRolesNoPuedenConsultar(String rol)
            throws Exception {

        mvc.perform(get("/planta/semaforo")
                        .with(user("operador").roles(rol)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void administradorPuedeConsultarConfiguracion()
            throws Exception {

        mvc.perform(get("/admin/semaforo"))
                .andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "JEFE_PLANTA", "TECNICO", "CONSULTA"
    })
    void otrosRolesNoPuedenAdministrar(String rol)
            throws Exception {

        mvc.perform(get("/admin/semaforo")
                        .with(user("operador").roles(rol)))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "JEFE_PLANTA", "TECNICO", "CONSULTA"
    })
    void otrosRolesNoPuedenModificar(String rol)
            throws Exception {

        long antes = auditoriaRepository.count();

        String[] rutas = {
                "/admin/semaforo/reglas/1",
                "/admin/semaforo/configuracion",
                "/admin/semaforo/clima/1"
        };

        for (String ruta : rutas) {
            mvc.perform(post(ruta)
                            .with(user("operador").roles(rol))
                            .with(csrf()))
                    .andExpect(status().isForbidden());
        }

        assertEquals(antes, auditoriaRepository.count());
        verifyNoInteractions(openMeteoClient);
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void administradorSinCsrfNoPuedeModificar()
            throws Exception {

        String[] rutas = {
                "/admin/semaforo/reglas/1",
                "/admin/semaforo/configuracion",
                "/admin/semaforo/clima/1"
        };

        for (String ruta : rutas) {
            mvc.perform(post(ruta))
                    .andExpect(status().isForbidden());
        }

        verifyNoInteractions(openMeteoClient);
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void actualizarReglaGeneraAuditoria()
            throws Exception {

        long antes = auditoriaRepository.count();

        mvc.perform(post("/admin/semaforo/reglas/1")
                        .with(csrf())
                        .param("color", "VERDE")
                        .param("diasMin", "26.01")
                        .param("horasCorteMin", "0")
                        .param("horasCorteMax", "0"))
                .andExpect(redirectedUrl("/admin/semaforo"))
                .andExpect(flash().attributeExists("mensajeExito"));

        assertEquals(antes + 1, auditoriaRepository.count());

        assertTrue(auditoriaRepository.findAll().stream()
                .anyMatch(a ->
                        "ReglaSemaforo".equals(a.getEntidad())
                        && "ACTUALIZAR".equals(a.getAccion())
                        && Long.valueOf(1).equals(a.getIdRegistro())
                        && "admin".equals(a.getUsuario().getUsername())
                        && a.getDetalle().contains("26.01")));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void actualizarConfiguracionGeneraAuditoria()
            throws Exception {

        long antes = auditoriaRepository.count();

        mvc.perform(post("/admin/semaforo/configuracion")
                        .with(csrf())
                        .param("lluviaBajaUmbralMm", "12.00")
                        .param("lluviaAltaUmbralMm", "35.00")
                        .param("vigenciaHidraulicaDias", "2")
                        .param("vigenciaClimaticaHoras", "24"))
                .andExpect(redirectedUrl("/admin/semaforo"))
                .andExpect(flash().attributeExists("mensajeExito"));

        assertEquals(antes + 1, auditoriaRepository.count());

        assertTrue(auditoriaRepository.findAll().stream()
                .anyMatch(a ->
                        "ConfiguracionClimaticaSemaforo"
                                .equals(a.getEntidad())
                        && "ACTUALIZAR".equals(a.getAccion())
                        && "admin".equals(a.getUsuario().getUsername())
                        && a.getDetalle().contains("12.00")));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void actualizarPronosticoGeneraAuditoria()
            throws Exception {

        when(openMeteoClient.consultarPronostico7Dias(1))
                .thenReturn(new PronosticoLluviaDto(
                        new BigDecimal("72.40"),
                        false,
                        "EN VIVO"));

        long antes = auditoriaRepository.count();

        mvc.perform(post("/admin/semaforo/clima/1")
                        .with(csrf()))
                .andExpect(redirectedUrl("/admin/semaforo"))
                .andExpect(flash().attributeExists("mensajeExito"));

        verify(openMeteoClient).consultarPronostico7Dias(1);

        assertEquals(antes + 1, auditoriaRepository.count());

        assertTrue(auditoriaRepository.findAll().stream()
                .anyMatch(a ->
                        "Embalse".equals(a.getEntidad())
                        && "ACTUALIZAR".equals(a.getAccion())
                        && Long.valueOf(1).equals(a.getIdRegistro())
                        && "admin".equals(a.getUsuario().getUsername())
                        && a.getDetalle().contains("72.40")));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void pronosticoEstimadoGeneraAdvertencia()
            throws Exception {

        when(openMeteoClient.consultarPronostico7Dias(1))
                .thenReturn(new PronosticoLluviaDto(
                        new BigDecimal("57.23"),
                        true,
                        "ESTIMADO"));

        long antes = auditoriaRepository.count();

        mvc.perform(post("/admin/semaforo/clima/1")
                        .with(csrf()))
                .andExpect(redirectedUrl("/admin/semaforo"))
                .andExpect(flash().attributeExists(
                        "mensajeAdvertencia"));

        assertEquals(antes + 1, auditoriaRepository.count());
    }

    @Test
    @WithMockUser(username = "inexistente", roles = "ADMIN")
    void administradorInexistenteNoPuedeActualizar()
            throws Exception {

        long antes = auditoriaRepository.count();

        mvc.perform(post("/admin/semaforo/clima/1")
                        .with(csrf()))
                .andExpect(status().isForbidden());

        assertEquals(antes, auditoriaRepository.count());
        verifyNoInteractions(openMeteoClient);
    }
}