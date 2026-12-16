package ec.edu.uce.hydrovolt.controller;

import ec.edu.uce.hydrovolt.model.Usuario;
import ec.edu.uce.hydrovolt.repository.UsuarioRepository;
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
class UsuarioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminPuedeVerListadoDeUsuarios() throws Exception {
        mockMvc.perform(get("/usuarios"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Gestión de usuarios y roles")))
                .andExpect(content().string(containsString("admin")))
                .andExpect(content().string(containsString("jefe.planta")));
    }

    @Test
    @WithMockUser(username = "jefe.planta", roles = "JEFE_PLANTA")
    void jefePlantaNoPuedeAccederAUsuarios() throws Exception {
        mockMvc.perform(get("/usuarios"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminPuedeCrearYCambiarEstadoDeUsuarioYValidarErrores() throws Exception {
        // Alta valida de administrador
        mockMvc.perform(post("/usuarios")
                        .with(csrf())
                        .param("username", "admin.prueba")
                        .param("password", "ClaveSegura2026!")
                        .param("rol", "ADMIN"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios"))
                .andExpect(flash().attributeExists("mensajeExito"));

        Usuario creado = usuarioRepository.findByUsername("admin.prueba")
                .orElseThrow();

        // Desactivar y reactivar el usuario creado
        mockMvc.perform(post("/usuarios/" + creado.getId() + "/estado")
                        .with(csrf())
                        .param("activo", "false"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios"))
                .andExpect(flash().attributeExists("mensajeExito"));

        mockMvc.perform(post("/usuarios/" + creado.getId() + "/estado")
                        .with(csrf())
                        .param("activo", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios"))
                .andExpect(flash().attributeExists("mensajeExito"));

        // Error de validacion Bean Validation (password muy corta)
        mockMvc.perform(post("/usuarios")
                        .with(csrf())
                        .param("username", "ab")
                        .param("password", "123")
                        .param("rol", "ADMIN"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios"))
                .andExpect(flash().attributeExists("mensajeError"));

        // Error de negocio manejado por @ExceptionHandler (usuario duplicado)
        mockMvc.perform(post("/usuarios")
                        .with(csrf())
                        .param("username", "admin.prueba")
                        .param("password", "ClaveSegura2026!")
                        .param("rol", "ADMIN"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios"))
                .andExpect(flash().attributeExists("mensajeError"));

        // Error al intentar cambiar estado de usuario inexistente
        mockMvc.perform(post("/usuarios/99999/estado")
                        .with(csrf())
                        .param("activo", "false"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios"))
                .andExpect(flash().attributeExists("mensajeError"));
    }
}
