package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.seguridad.UsuarioCreateRequest;
import ec.edu.uce.hydrovolt.model.Planta;
import ec.edu.uce.hydrovolt.model.Usuario;
import ec.edu.uce.hydrovolt.model.enums.RolUsuario;
import ec.edu.uce.hydrovolt.repository.PlantaRepository;
import ec.edu.uce.hydrovolt.repository.UsuarioRepository;
import ec.edu.uce.hydrovolt.service.AuditoriaService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceImplTest {

    private static final String PASSWORD = "Prueba2026!";
    private static final String HASH = "hash-bcrypt-prueba";

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PlantaRepository plantaRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuditoriaService auditoriaService;

    @InjectMocks
    private UsuarioServiceImpl usuarioService;

    @AfterEach
    void limpiarContextoSeguridad() {
        SecurityContextHolder.clearContext();
    }

    private void autenticarAdministrador() {

        Usuario admin = new Usuario();
        admin.setId(1);
        admin.setUsername("admin");
        admin.setRol(RolUsuario.ADMIN);
        admin.setActivo(true);

        autenticar("admin", "ROLE_ADMIN");

        when(usuarioRepository.findByUsername("admin"))
                .thenReturn(Optional.of(admin));
    }

    private void autenticar(String username, String autoridad) {

        var authentication =
                new UsernamePasswordAuthenticationToken(
                        username,
                        null,
                        List.of(new SimpleGrantedAuthority(autoridad))
                );

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);
    }

    private void simularGuardado() {

        when(usuarioRepository.save(any(Usuario.class)))
                .thenAnswer(invocation -> {
                    Usuario usuario = invocation.getArgument(0);
                    usuario.setId(3);
                    return usuario;
                });
    }

    @Test
    void debeListarUsuariosOrdenadosPorUsername() {

        Usuario usuario = new Usuario();
        usuario.setUsername("admin");

        Sort orden = Sort.by(Sort.Direction.ASC, "username");

        when(usuarioRepository.findAll(orden))
                .thenReturn(List.of(usuario));

        List<Usuario> resultado = usuarioService.listarUsuarios();

        assertEquals(1, resultado.size());
        assertEquals("admin", resultado.getFirst().getUsername());

        verify(usuarioRepository).findAll(orden);
    }

    @Test
    void debeCrearAdministradorConPasswordCodificadaYAuditoria() {

        autenticarAdministrador();
        simularGuardado();

        UsuarioCreateRequest request = new UsuarioCreateRequest(
                "  ADMIN.NUEVO  ",
                PASSWORD,
                RolUsuario.ADMIN,
                null
        );

        when(passwordEncoder.encode(PASSWORD))
                .thenReturn(HASH);

        Usuario resultado = usuarioService.crearUsuario(request);

        assertEquals("admin.nuevo", resultado.getUsername());
        assertEquals(HASH, resultado.getPasswordHash());
        assertNotEquals(PASSWORD, resultado.getPasswordHash());
        assertEquals(RolUsuario.ADMIN, resultado.getRol());
        assertTrue(resultado.isActivo());
        assertEquals(0, resultado.getIntentosFallidos());
        assertNull(resultado.getBloqueadoHasta());
        assertNull(resultado.getPlanta());

        verify(passwordEncoder).encode(PASSWORD);
        verify(usuarioRepository).save(resultado);
        verifyNoInteractions(plantaRepository);

        verify(auditoriaService).registrar(
                1, "CREAR", "Usuario", 3L,
                "Creacion del usuario admin.nuevo"
        );
    }

    @Test
    void debeCrearJefeConPlantaAsignadaYAuditoria() {

        autenticarAdministrador();
        simularGuardado();

        Planta planta = new Planta();
        planta.setId(1);

        UsuarioCreateRequest request = new UsuarioCreateRequest(
                "jefe.nuevo",
                PASSWORD,
                RolUsuario.JEFE_PLANTA,
                1
        );

        when(plantaRepository.findById(1))
                .thenReturn(Optional.of(planta));

        when(passwordEncoder.encode(PASSWORD))
                .thenReturn(HASH);

        Usuario resultado = usuarioService.crearUsuario(request);

        assertEquals(RolUsuario.JEFE_PLANTA, resultado.getRol());
        assertEquals(planta, resultado.getPlanta());
        assertTrue(resultado.isActivo());

        verify(plantaRepository).findById(1);
        verify(usuarioRepository).save(resultado);

        verify(auditoriaService).registrar(
                1, "CREAR", "Usuario", 3L,
                "Creacion del usuario jefe.nuevo"
        );
    }

    @Test
    void debeRechazarUsuarioDuplicado() {

        UsuarioCreateRequest request = new UsuarioCreateRequest(
                "ADMIN", PASSWORD, RolUsuario.ADMIN, null
        );

        when(usuarioRepository.existsByUsernameIgnoreCase("admin"))
                .thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> usuarioService.crearUsuario(request)
        );

        verify(usuarioRepository, never()).save(any(Usuario.class));
        verifyNoInteractions(passwordEncoder, auditoriaService);
    }

    @Test
    void debeRechazarPasswordMenorAOchoCaracteres() {

        UsuarioCreateRequest request = new UsuarioCreateRequest(
                "usuario.nuevo", "1234567", RolUsuario.ADMIN, null
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> usuarioService.crearUsuario(request)
        );

        verifyNoInteractions(
                usuarioRepository, passwordEncoder, auditoriaService
        );
    }

    @Test
    void debeRechazarPasswordMayorA72Bytes() {

        UsuarioCreateRequest request = new UsuarioCreateRequest(
                "usuario.nuevo", "a".repeat(73), RolUsuario.ADMIN, null
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> usuarioService.crearUsuario(request)
        );

        verifyNoInteractions(
                usuarioRepository, passwordEncoder, auditoriaService
        );
    }

    @Test
    void debeRechazarUsernameDemasiadoCorto() {

        UsuarioCreateRequest request = new UsuarioCreateRequest(
                "ab", PASSWORD, RolUsuario.ADMIN, null
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> usuarioService.crearUsuario(request)
        );

        verifyNoInteractions(
                usuarioRepository, passwordEncoder, auditoriaService
        );
    }

    @Test
    void debeRechazarUsuarioSinRol() {

        UsuarioCreateRequest request = new UsuarioCreateRequest(
                "usuario.nuevo", PASSWORD, null, null
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> usuarioService.crearUsuario(request)
        );

        verifyNoInteractions(
                usuarioRepository, passwordEncoder, auditoriaService
        );
    }

    @Test
    void debeRechazarJefeSinPlanta() {

        UsuarioCreateRequest request = new UsuarioCreateRequest(
                "jefe.nuevo", PASSWORD, RolUsuario.JEFE_PLANTA, null
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> usuarioService.crearUsuario(request)
        );

        verify(usuarioRepository, never()).save(any(Usuario.class));
        verifyNoInteractions(passwordEncoder, auditoriaService);
    }

    @Test
    void debeRechazarPlantaInexistente() {

        UsuarioCreateRequest request = new UsuarioCreateRequest(
                "jefe.nuevo", PASSWORD, RolUsuario.JEFE_PLANTA, 999
        );

        when(plantaRepository.findById(999))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> usuarioService.crearUsuario(request)
        );

        verify(usuarioRepository, never()).save(any(Usuario.class));
        verifyNoInteractions(passwordEncoder, auditoriaService);
    }

    @Test
    void debeDesactivarUsuarioYRegistrarAuditoria() {

        autenticarAdministrador();

        Usuario usuario = new Usuario();
        usuario.setId(2);
        usuario.setUsername("jefe.planta");
        usuario.setActivo(true);

        when(usuarioRepository.findById(2))
                .thenReturn(Optional.of(usuario));

        usuarioService.cambiarEstado(2, false);

        assertFalse(usuario.isActivo());
        verify(usuarioRepository).save(usuario);

        verify(auditoriaService).registrar(
                1, "DESACTIVAR", "Usuario", 2L,
                "DESACTIVAR usuario jefe.planta"
        );
    }

    @Test
    void debeActivarUsuarioYRegistrarAuditoria() {

        autenticarAdministrador();

        Usuario usuario = new Usuario();
        usuario.setId(2);
        usuario.setUsername("jefe.planta");
        usuario.setActivo(false);

        when(usuarioRepository.findById(2))
                .thenReturn(Optional.of(usuario));

        usuarioService.cambiarEstado(2, true);

        assertTrue(usuario.isActivo());
        verify(usuarioRepository).save(usuario);

        verify(auditoriaService).registrar(
                1, "ACTIVAR", "Usuario", 2L,
                "ACTIVAR usuario jefe.planta"
        );
    }

    @Test
    void debeRechazarCambioDeEstadoDeUsuarioInexistente() {

        when(usuarioRepository.findById(999))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> usuarioService.cambiarEstado(999, false)
        );

        verify(usuarioRepository, never()).save(any(Usuario.class));
        verifyNoInteractions(auditoriaService);
    }

    @Test
    void debeImpedirQueAdministradorDesactiveSuCuenta() {

        autenticarAdministrador();

        Usuario admin = new Usuario();
        admin.setId(1);
        admin.setUsername("admin");
        admin.setActivo(true);

        when(usuarioRepository.findById(1))
                .thenReturn(Optional.of(admin));

        assertThrows(
                IllegalArgumentException.class,
                () -> usuarioService.cambiarEstado(1, false)
        );

        assertTrue(admin.isActivo());

        verify(usuarioRepository, never()).save(any(Usuario.class));
        verifyNoInteractions(auditoriaService);
    }

    @Test
    void noDebeRegistrarAuditoriaSiEstadoNoCambia() {

        autenticarAdministrador();

        Usuario usuario = new Usuario();
        usuario.setId(2);
        usuario.setActivo(true);

        when(usuarioRepository.findById(2))
                .thenReturn(Optional.of(usuario));

        usuarioService.cambiarEstado(2, true);

        verify(usuarioRepository, never()).save(any(Usuario.class));
        verifyNoInteractions(auditoriaService);
    }

    @Test
    void debeRechazarCreacionSinAutenticacion() {

        SecurityContextHolder.clearContext();

        UsuarioCreateRequest request = new UsuarioCreateRequest(
                "admin.nuevo", PASSWORD, RolUsuario.ADMIN, null
        );

        assertThrows(
                AccessDeniedException.class,
                () -> usuarioService.crearUsuario(request)
        );

        verify(usuarioRepository, never()).save(any(Usuario.class));
        verifyNoInteractions(passwordEncoder, auditoriaService);
    }

    @Test
    void debeImpedirQueJefeDePlantaCreeUsuarios() {

        Usuario jefe = new Usuario();
        jefe.setId(2);
        jefe.setUsername("jefe.planta");
        jefe.setRol(RolUsuario.JEFE_PLANTA);
        jefe.setActivo(true);

        autenticar("jefe.planta", "ROLE_JEFE_PLANTA");

        when(usuarioRepository.findByUsername("jefe.planta"))
                .thenReturn(Optional.of(jefe));

        UsuarioCreateRequest request = new UsuarioCreateRequest(
                "admin.nuevo", PASSWORD, RolUsuario.ADMIN, null
        );

        assertThrows(
                AccessDeniedException.class,
                () -> usuarioService.crearUsuario(request)
        );

        verify(usuarioRepository, never()).save(any(Usuario.class));
        verifyNoInteractions(passwordEncoder, auditoriaService);
    }

    @Test
    void debeRechazarAdministradorDesactivado() {

        Usuario admin = new Usuario();
        admin.setId(1);
        admin.setUsername("admin");
        admin.setRol(RolUsuario.ADMIN);
        admin.setActivo(false);

        autenticar("admin", "ROLE_ADMIN");

        when(usuarioRepository.findByUsername("admin"))
                .thenReturn(Optional.of(admin));

        UsuarioCreateRequest request = new UsuarioCreateRequest(
                "admin.nuevo", PASSWORD, RolUsuario.ADMIN, null
        );

        assertThrows(
                AccessDeniedException.class,
                () -> usuarioService.crearUsuario(request)
        );

        verify(usuarioRepository, never()).save(any(Usuario.class));
        verifyNoInteractions(passwordEncoder, auditoriaService);
    }

    @Test
    void debeListarPlantasOrdenadasPorNombre() {

        Planta planta = new Planta();
        planta.setId(1);
        planta.setNombre("Planta Agroindustrial Lacteos del Pichincha S.A.");

        when(plantaRepository.findAll(Sort.by(Sort.Direction.ASC, "nombre")))
                .thenReturn(List.of(planta));

        List<Planta> resultado = usuarioService.listarPlantas();

        assertEquals(1, resultado.size());
        assertEquals("Planta Agroindustrial Lacteos del Pichincha S.A.",
                resultado.getFirst().getNombre());
    }

    @Test
    void debeRechazarUsernameNuloYPasswordNula() {

        UsuarioCreateRequest sinUsername = new UsuarioCreateRequest(
                null, PASSWORD, RolUsuario.ADMIN, null
        );
        UsuarioCreateRequest sinPassword = new UsuarioCreateRequest(
                "admin.nuevo", null, RolUsuario.ADMIN, null
        );

        assertThrows(IllegalArgumentException.class,
                () -> usuarioService.crearUsuario(sinUsername));
        assertThrows(IllegalArgumentException.class,
                () -> usuarioService.crearUsuario(sinPassword));

        verifyNoInteractions(usuarioRepository, passwordEncoder, auditoriaService);
    }
}
