
package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.model.RegistroAcceso;
import ec.edu.uce.hydrovolt.model.Usuario;
import ec.edu.uce.hydrovolt.model.enums.ResultadoAcceso;
import ec.edu.uce.hydrovolt.repository.RegistroAccesoRepository;
import ec.edu.uce.hydrovolt.repository.UsuarioRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RegistroAccesoServiceImplTest {

    private static final String USERNAME = "usuario_prueba";

    @Mock
    private RegistroAccesoRepository registroAccesoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private RegistroAccesoServiceImpl service;

    private Usuario usuario;

    @BeforeEach
    void setUp() {
        usuario = new Usuario();
        usuario.setId(1);
        usuario.setUsername(USERNAME);
        usuario.setActivo(true);
        usuario.setIntentosFallidos(0);
        usuario.setBloqueadoHasta(null);
    }

    @Test
    void debeReiniciarIntentosCuandoAccesoEsExitoso() {

        usuario.setIntentosFallidos(3);

        when(usuarioRepository.findByUsernameForUpdate(USERNAME))
                .thenReturn(Optional.of(usuario));

        service.registrarExitoso(USERNAME);

        assertEquals(0, usuario.getIntentosFallidos());
        assertNull(usuario.getBloqueadoHasta());

        verify(usuarioRepository).save(usuario);

        RegistroAcceso registro = capturarRegistro();

        assertEquals(ResultadoAcceso.EXITOSO, registro.getResultado());
        assertEquals(usuario, registro.getUsuario());
        assertEquals(USERNAME, registro.getUsernameIntentado());
    }

    @Test
    void debeIncrementarContadorCuandoAccesoFalla() {

        when(usuarioRepository.findByUsernameForUpdate(USERNAME))
                .thenReturn(Optional.of(usuario));

        service.registrarFallido(USERNAME);

        assertEquals(1, usuario.getIntentosFallidos());
        assertNull(usuario.getBloqueadoHasta());

        verify(usuarioRepository).save(usuario);

        assertEquals(
                ResultadoAcceso.FALLIDO,
                capturarRegistro().getResultado());
    }

    @Test
    void debeBloquearUsuarioDespuesDeCincoIntentos() {

        usuario.setIntentosFallidos(4);

        when(usuarioRepository.findByUsernameForUpdate(USERNAME))
                .thenReturn(Optional.of(usuario));

        LocalDateTime antes = LocalDateTime.now();

        service.registrarFallido(USERNAME);

        LocalDateTime despues = LocalDateTime.now();

        assertEquals(5, usuario.getIntentosFallidos());
        assertNotNull(usuario.getBloqueadoHasta());

        assertFalse(usuario.getBloqueadoHasta()
                .isBefore(antes.plusMinutes(10)));

        assertFalse(usuario.getBloqueadoHasta()
                .isAfter(despues.plusMinutes(10)));

        verify(usuarioRepository).save(usuario);

        assertEquals(
                ResultadoAcceso.BLOQUEADO,
                capturarRegistro().getResultado());
    }

    @Test
    void noDebeExtenderUnBloqueoVigente() {

        LocalDateTime bloqueoOriginal =
                LocalDateTime.now().plusMinutes(5);

        usuario.setIntentosFallidos(5);
        usuario.setBloqueadoHasta(bloqueoOriginal);

        when(usuarioRepository.findByUsernameForUpdate(USERNAME))
                .thenReturn(Optional.of(usuario));

        service.registrarFallido(USERNAME);

        assertEquals(5, usuario.getIntentosFallidos());
        assertEquals(bloqueoOriginal, usuario.getBloqueadoHasta());

        verify(usuarioRepository, never()).save(any(Usuario.class));

        assertEquals(
                ResultadoAcceso.BLOQUEADO,
                capturarRegistro().getResultado());
    }

    @Test
    void debeReiniciarContadorCuandoBloqueoExpira() {

        usuario.setIntentosFallidos(5);
        usuario.setBloqueadoHasta(
                LocalDateTime.now().minusMinutes(1));

        when(usuarioRepository.findByUsernameForUpdate(USERNAME))
                .thenReturn(Optional.of(usuario));

        service.registrarFallido(USERNAME);

        assertEquals(1, usuario.getIntentosFallidos());
        assertNull(usuario.getBloqueadoHasta());

        verify(usuarioRepository).save(usuario);

        assertEquals(
                ResultadoAcceso.FALLIDO,
                capturarRegistro().getResultado());
    }

    @Test
    void debeRegistrarIntentoDeUsuarioInexistente() {

        when(usuarioRepository.findByUsernameForUpdate(USERNAME))
                .thenReturn(Optional.empty());

        service.registrarFallido(USERNAME);

        RegistroAcceso registro = capturarRegistro();

        assertNull(registro.getUsuario());
        assertEquals(USERNAME, registro.getUsernameIntentado());
        assertEquals(ResultadoAcceso.FALLIDO, registro.getResultado());

        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void noDebeIncrementarIntentosDeUsuarioDesactivado() {

        usuario.setActivo(false);

        when(usuarioRepository.findByUsernameForUpdate(USERNAME))
                .thenReturn(Optional.of(usuario));

        service.registrarFallido(USERNAME);

        assertEquals(0, usuario.getIntentosFallidos());
        assertNull(usuario.getBloqueadoHasta());

        verify(usuarioRepository, never()).save(any(Usuario.class));

        assertEquals(
                ResultadoAcceso.FALLIDO,
                capturarRegistro().getResultado());
    }

    @Test
    void debeLimitarLongitudDelUsernameRegistrado() {

        String usernameLargo = "a".repeat(60);

        when(usuarioRepository.findByUsernameForUpdate(usernameLargo))
                .thenReturn(Optional.empty());

        service.registrarFallido(usernameLargo);

        RegistroAcceso registro = capturarRegistro();

        assertEquals(40, registro.getUsernameIntentado().length());
        assertEquals(ResultadoAcceso.FALLIDO, registro.getResultado());
    }

    @Test
    void debeRegistrarIntentoConUsernameNulo() {

        service.registrarFallido(null);

        RegistroAcceso registro = capturarRegistro();

        assertNull(registro.getUsuario());
        assertEquals("", registro.getUsernameIntentado());
        assertEquals(ResultadoAcceso.FALLIDO, registro.getResultado());

        verifyNoInteractions(usuarioRepository);
    }

    @Test
    void debeListarRegistrosDeFormaPaginada() {

        Pageable pageable = PageRequest.of(0, 20);

        Page<RegistroAcceso> pagina = Page.empty(pageable);

        when(registroAccesoRepository
                .findAllByOrderByFechaHoraDesc(pageable))
                .thenReturn(pagina);

        Page<RegistroAcceso> resultado = service.listar(pageable);

        assertSame(pagina, resultado);

        verify(registroAccesoRepository)
                .findAllByOrderByFechaHoraDesc(pageable);
    }

    private RegistroAcceso capturarRegistro() {

        ArgumentCaptor<RegistroAcceso> captor =
                ArgumentCaptor.forClass(RegistroAcceso.class);

        verify(registroAccesoRepository).save(captor.capture());

        return captor.getValue();
    }
}
