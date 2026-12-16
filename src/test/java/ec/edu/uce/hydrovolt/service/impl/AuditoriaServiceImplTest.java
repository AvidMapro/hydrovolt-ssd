package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.exception.BusinessValidationException;
import ec.edu.uce.hydrovolt.exception.ResourceNotFoundException;
import ec.edu.uce.hydrovolt.model.Auditoria;
import ec.edu.uce.hydrovolt.model.Usuario;
import ec.edu.uce.hydrovolt.repository.AuditoriaRepository;
import ec.edu.uce.hydrovolt.repository.UsuarioRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditoriaServiceImplTest {

    @Mock
    private AuditoriaRepository auditoriaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private AuditoriaServiceImpl auditoriaService;

    @Test
    void debeRegistrarAuditoriaCorrectamente() {

        Usuario usuario = new Usuario();
        usuario.setId(1);
        usuario.setUsername("admin");

        when(usuarioRepository.findById(1))
                .thenReturn(Optional.of(usuario));

        LocalDateTime antes = LocalDateTime.now();

        auditoriaService.registrar(
                1,
                "CREAR",
                "Usuario",
                3L,
                "Creacion del usuario jefe.nuevo"
        );

        LocalDateTime despues = LocalDateTime.now();

        ArgumentCaptor<Auditoria> captor =
                ArgumentCaptor.forClass(Auditoria.class);

        verify(auditoriaRepository).save(captor.capture());

        Auditoria registro = captor.getValue();

        assertEquals(usuario, registro.getUsuario());
        assertEquals("CREAR", registro.getAccion());
        assertEquals("Usuario", registro.getEntidad());
        assertEquals(3L, registro.getIdRegistro());

        assertEquals(
                "Creacion del usuario jefe.nuevo",
                registro.getDetalle()
        );

        assertNotNull(registro.getFechaHora());
        assertFalse(registro.getFechaHora().isBefore(antes));
        assertFalse(registro.getFechaHora().isAfter(despues));
    }

    @Test
    void debeEliminarEspaciosDeAccionYEntidad() {

        Usuario usuario = new Usuario();
        usuario.setId(1);

        when(usuarioRepository.findById(1))
                .thenReturn(Optional.of(usuario));

        auditoriaService.registrar(
                1, " CREAR ", " Usuario ", 3L, null
        );

        ArgumentCaptor<Auditoria> captor =
                ArgumentCaptor.forClass(Auditoria.class);

        verify(auditoriaRepository).save(captor.capture());

        assertEquals("CREAR", captor.getValue().getAccion());
        assertEquals("Usuario", captor.getValue().getEntidad());
        assertNull(captor.getValue().getDetalle());
    }

    @Test
    void debeRechazarUsuarioResponsableInexistente() {

        when(usuarioRepository.findById(999))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> auditoriaService.registrar(
                        999, "CREAR", "Usuario", 3L, null
                )
        );

        verifyNoInteractions(auditoriaRepository);
    }

    @ParameterizedTest
    @MethodSource("datosInvalidosAuditoria")
    void debeRechazarDatosInvalidosDeAuditoria(
            Integer usuarioId,
            String accion,
            String entidad,
            Long idRegistro) {

        assertThrows(
                BusinessValidationException.class,
                () -> auditoriaService.registrar(
                        usuarioId, accion, entidad, idRegistro, null
                )
        );

        verifyNoInteractions(
                usuarioRepository, auditoriaRepository
        );
    }

    private static Stream<Arguments> datosInvalidosAuditoria() {
        return Stream.of(
                Arguments.of(null, "CREAR", "Usuario", 3L),
                Arguments.of(0, "CREAR", "Usuario", 3L),
                Arguments.of(1, null, "Usuario", 3L),
                Arguments.of(1, " ", "Usuario", 3L),
                Arguments.of(1, "A".repeat(21), "Usuario", 3L),
                Arguments.of(1, "CREAR", null, 3L),
                Arguments.of(1, "CREAR", "", 3L),
                Arguments.of(1, "CREAR", "E".repeat(41), 3L),
                Arguments.of(1, "CREAR", "Usuario", null),
                Arguments.of(1, "CREAR", "Usuario", 0L)
        );
    }

    @Test
    void debeListarAuditoriasPaginadas() {

        PageRequest pageable = PageRequest.of(0, 20);

        Auditoria registro = new Auditoria();
        registro.setAccion("CREAR");
        registro.setEntidad("Usuario");

        Page<Auditoria> pagina = new PageImpl<>(
                List.of(registro), pageable, 1
        );

        when(auditoriaRepository
                .findAllByOrderByFechaHoraDesc(pageable))
                .thenReturn(pagina);

        Page<Auditoria> resultado =
                auditoriaService.listar(pageable);

        assertEquals(1, resultado.getTotalElements());
        assertEquals(20, resultado.getSize());
        assertEquals("CREAR",
                resultado.getContent().getFirst().getAccion());

        verify(auditoriaRepository)
                .findAllByOrderByFechaHoraDesc(pageable);
    }
}
