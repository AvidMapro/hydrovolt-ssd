package ec.edu.uce.hydrovolt.config;

import ec.edu.uce.hydrovolt.model.Usuario;
import ec.edu.uce.hydrovolt.repository.RegistroAccesoRepository;
import ec.edu.uce.hydrovolt.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SecurityAuthFlowTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserDetailsService userDetailsService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private RegistroAccesoRepository registroAccesoRepository;

    @Test
    void loginExitosoRedirigeADashboardYRegistraAcceso() throws Exception {
        long antes = registroAccesoRepository.count();

        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "admin")
                        .param("password", "Admin2026!"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"));

        assertEquals(antes + 1, registroAccesoRepository.count());
    }

    @Test
    void loginFallidoConYSinUsernameRedirigeALoginErrorYRegistraAcceso() throws Exception {
        long antes = registroAccesoRepository.count();

        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "  admin  ")
                        .param("password", "ClaveIncorrecta!"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));

        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("password", "ClaveIncorrecta!"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));

        assertEquals(antes + 2, registroAccesoRepository.count());
    }

    @Test
    void userDetailsServiceEvaluaUsuarioValidoBloqueadoExpiradoEInexistente() {
        UserDetails activo = userDetailsService.loadUserByUsername("admin");
        assertTrue(activo.isEnabled());
        assertTrue(activo.isAccountNonLocked());

        Usuario jefe = usuarioRepository.findByUsername("jefe.planta").orElseThrow();
        jefe.setBloqueadoHasta(LocalDateTime.now().plusMinutes(10));
        usuarioRepository.saveAndFlush(jefe);

        UserDetails bloqueado = userDetailsService.loadUserByUsername("jefe.planta");
        assertFalse(bloqueado.isAccountNonLocked());

        jefe.setBloqueadoHasta(LocalDateTime.now().minusMinutes(1));
        jefe.setActivo(false);
        usuarioRepository.saveAndFlush(jefe);

        UserDetails desbloqueadoInactivo = userDetailsService.loadUserByUsername("jefe.planta");
        assertTrue(desbloqueadoInactivo.isAccountNonLocked());
        assertFalse(desbloqueadoInactivo.isEnabled());

        assertThrows(UsernameNotFoundException.class,
                () -> userDetailsService.loadUserByUsername("usuario.inexistente"));
    }
}
