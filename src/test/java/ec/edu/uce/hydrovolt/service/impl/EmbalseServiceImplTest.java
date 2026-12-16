package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.exception.BusinessValidationException;
import ec.edu.uce.hydrovolt.exception.ResourceNotFoundException;
import ec.edu.uce.hydrovolt.model.CurvaAlturaVolumen;
import ec.edu.uce.hydrovolt.model.Embalse;
import ec.edu.uce.hydrovolt.model.LecturaEmbalse;
import ec.edu.uce.hydrovolt.model.ReglaSemaforo;
import ec.edu.uce.hydrovolt.model.Usuario;
import ec.edu.uce.hydrovolt.model.enums.ColorSemaforo;
import ec.edu.uce.hydrovolt.model.enums.RolUsuario;
import ec.edu.uce.hydrovolt.dto.embalse.LecturaEmbalseRequest;
import ec.edu.uce.hydrovolt.dto.embalse.SemaforoResumenDto;
import ec.edu.uce.hydrovolt.repository.UsuarioRepository;
import ec.edu.uce.hydrovolt.service.AuditoriaService;
import org.junit.jupiter.api.AfterEach;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.LocalDate;
import ec.edu.uce.hydrovolt.repository.CurvaAlturaVolumenRepository;
import ec.edu.uce.hydrovolt.repository.EmbalseRepository;
import ec.edu.uce.hydrovolt.repository.LecturaEmbalseRepository;
import ec.edu.uce.hydrovolt.service.OpenMeteoClient;
import ec.edu.uce.hydrovolt.service.SemaforoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import org.springframework.mock.web.MockMultipartFile;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmbalseServiceImplTest {

    @Mock
    private EmbalseRepository embalseRepository;

    @Mock
    private CurvaAlturaVolumenRepository curvaRepository;

    @Mock
    private LecturaEmbalseRepository lecturaEmbalseRepository;

    @Mock
    private OpenMeteoClient openMeteoClient;

    @Mock
    private SemaforoService semaforoService;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private AuditoriaService auditoriaService;

    @InjectMocks
    private EmbalseServiceImpl service;

    private Embalse mazar;
    private Embalse amaluza;

    @BeforeEach
    void setUp() {
        mazar = crearEmbalse(1, "Mazar", "2115", "2153");
        amaluza = crearEmbalse(2, "Amaluza", "1978", "1991");
    }

    @Test
    void debeListarEmbalsesOrdenadosPorNombre() {
        Sort orden = Sort.by(Sort.Direction.ASC, "nombre");

        when(embalseRepository.findAll(orden))
                .thenReturn(List.of(amaluza, mazar));

        List<Embalse> resultado = service.listarEmbalses();

        assertEquals(2, resultado.size());
        assertEquals("Amaluza", resultado.getFirst().getNombre());
        assertEquals("Mazar", resultado.getLast().getNombre());

        verify(embalseRepository).findAll(orden);
    }

    @Test
    void debeCalcularVolumenMinimoMazar() {
        prepararMazar();

        assertEquals(new BigDecimal("0.000"),
                service.calcularAguaUtil(
                        1, new BigDecimal("2115")));
    }

    @Test
    void debeObtenerVolumenExactoMazar() {
        prepararMazar();

        assertEquals(new BigDecimal("101.000"),
                service.calcularAguaUtil(
                        1, new BigDecimal("2130")));
    }

    @Test
    void debeInterpolarVolumenMazar() {
        prepararMazar();

        assertEquals(new BigDecimal("122.750"),
                service.calcularAguaUtil(
                        1, new BigDecimal("2132.50")));
    }

    @Test
    void debeCalcularVolumenMaximoMazar() {
        prepararMazar();

        assertEquals(new BigDecimal("310.000"),
                service.calcularAguaUtil(
                        1, new BigDecimal("2153")));
    }

    @Test
    void debeCalcularVolumenMinimoAmaluza() {
        prepararAmaluza();

        assertEquals(new BigDecimal("0.000"),
                service.calcularAguaUtil(
                        2, new BigDecimal("1978")));
    }

    @Test
    void debeObtenerVolumenExactoAmaluza() {
        prepararAmaluza();

        assertEquals(new BigDecimal("39.500"),
                service.calcularAguaUtil(
                        2, new BigDecimal("1984")));
    }

    @Test
    void debeInterpolarVolumenAmaluza() {
        prepararAmaluza();

        assertEquals(new BigDecimal("51.750"),
                service.calcularAguaUtil(
                        2, new BigDecimal("1985.50")));
    }

    @Test
    void debeCalcularVolumenMaximoAmaluza() {
        prepararAmaluza();

        assertEquals(new BigDecimal("100.000"),
                service.calcularAguaUtil(
                        2, new BigDecimal("1991")));
    }

    @Test
    void debeRechazarCotaInferiorAlMinimo() {
        when(embalseRepository.findById(1))
                .thenReturn(Optional.of(mazar));

        assertThrows(BusinessValidationException.class,
                () -> service.calcularAguaUtil(
                        1, new BigDecimal("2114")));

        verifyNoInteractions(curvaRepository);
    }

    @Test
    void debeRechazarCotaSuperiorAlMaximo() {
        when(embalseRepository.findById(2))
                .thenReturn(Optional.of(amaluza));

        assertThrows(BusinessValidationException.class,
                () -> service.calcularAguaUtil(
                        2, new BigDecimal("1992")));

        verifyNoInteractions(curvaRepository);
    }

    @Test
    void debeRechazarCotaNula() {
        when(embalseRepository.findById(1))
                .thenReturn(Optional.of(mazar));

        assertThrows(BusinessValidationException.class,
                () -> service.calcularAguaUtil(1, null));

        verifyNoInteractions(curvaRepository);
    }

    @Test
    void debeRechazarEmbalseInexistente() {
        when(embalseRepository.findById(99))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.calcularAguaUtil(
                        99, new BigDecimal("2130")));

        verifyNoInteractions(curvaRepository);
    }

    @Test
    void debeRechazarIdNulo() {
        assertThrows(BusinessValidationException.class,
                () -> service.calcularAguaUtil(
                        null, new BigDecimal("2130")));

        verifyNoInteractions(embalseRepository, curvaRepository);
    }

    @Test
    void debeRechazarIdInvalido() {
        assertThrows(BusinessValidationException.class,
                () -> service.calcularAguaUtil(
                        0, new BigDecimal("2130")));

        verifyNoInteractions(embalseRepository, curvaRepository);
    }

    @Test
    void debeRechazarCurvaVacia() {
        when(embalseRepository.findById(1))
                .thenReturn(Optional.of(mazar));

        when(curvaRepository
                .findByEmbalseIdOrderByCotaMsnmAsc(1))
                .thenReturn(List.of());

        assertThrows(BusinessValidationException.class,
                () -> service.calcularAguaUtil(
                        1, new BigDecimal("2130")));
    }

    @Test
    void debeRechazarCurvaConUnSoloPunto() {
        when(embalseRepository.findById(1))
                .thenReturn(Optional.of(mazar));

        when(curvaRepository
                .findByEmbalseIdOrderByCotaMsnmAsc(1))
                .thenReturn(List.of(
                        crearPunto(mazar, "2130", "101")));

        assertThrows(BusinessValidationException.class,
                () -> service.calcularAguaUtil(
                        1, new BigDecimal("2130")));
    }

    @Test
    void debeRechazarCotaFueraDeLaCurva() {
        when(embalseRepository.findById(1))
                .thenReturn(Optional.of(mazar));

        when(curvaRepository
                .findByEmbalseIdOrderByCotaMsnmAsc(1))
                .thenReturn(List.of(
                        crearPunto(mazar, "2120", "28.500"),
                        crearPunto(mazar, "2130", "101.000")));

        assertThrows(BusinessValidationException.class,
                () -> service.calcularAguaUtil(
                        1, new BigDecimal("2140")));
    }

    @Test
    void debeRechazarCurvaConVolumenDecreciente() {
        when(embalseRepository.findById(1))
                .thenReturn(Optional.of(mazar));

        when(curvaRepository
                .findByEmbalseIdOrderByCotaMsnmAsc(1))
                .thenReturn(List.of(
                        crearPunto(mazar, "2130", "101.000"),
                        crearPunto(mazar, "2135", "90.000")));

        assertThrows(BusinessValidationException.class,
                () -> service.calcularAguaUtil(
                        1, new BigDecimal("2132.50")));
    }

    @Test
    void debeListarLecturasPaginadas() {
        PageRequest pageable = PageRequest.of(0, 20);

        LecturaEmbalse lectura = new LecturaEmbalse();
        lectura.setId(1L);
        lectura.setEmbalse(mazar);

        Page<LecturaEmbalse> pagina =
                new PageImpl<>(List.of(lectura), pageable, 1);

        when(embalseRepository.findById(1))
                .thenReturn(Optional.of(mazar));

        when(lecturaEmbalseRepository
                .findByEmbalseIdOrderByFechaDesc(1, pageable))
                .thenReturn(pagina);

        Page<LecturaEmbalse> resultado =
                service.listarLecturas(1, pageable);

        assertEquals(1, resultado.getTotalElements());
        assertEquals(20, resultado.getSize());
        assertEquals(1L, resultado.getContent().getFirst().getId());

        verify(lecturaEmbalseRepository)
                .findByEmbalseIdOrderByFechaDesc(1, pageable);
    }

    @Test
    void debeCalcularPerdidaDiariaPositiva() {
        BigDecimal resultado = service.calcularPerdidaDiaria(
                new BigDecimal("100"), new BigDecimal("200"));

        assertEquals(0,
                new BigDecimal("8.6400").compareTo(resultado));
    }

    @Test
    void debeCalcularPerdidaDiariaNegativa() {
        BigDecimal resultado = service.calcularPerdidaDiaria(
                new BigDecimal("200"), new BigDecimal("100"));

        assertEquals(0,
                new BigDecimal("-8.6400").compareTo(resultado));
    }

    @Test
    void debeCalcularPerdidaCeroConCaudalesIguales() {
        BigDecimal resultado = service.calcularPerdidaDiaria(
                new BigDecimal("100"), new BigDecimal("100"));

        assertEquals(0, resultado.signum());
    }

    @Test
    void debeAceptarCaudalesEnCero() {
        BigDecimal resultado = service.calcularPerdidaDiaria(
                BigDecimal.ZERO, BigDecimal.ZERO);

        assertEquals(0, resultado.signum());
    }

    @Test
    void debeCalcularDiasReservaMazar() {
        BigDecimal resultado = service.calcularDiasReserva(
                new BigDecimal("122.750"),
                new BigDecimal("8.6400"));

        assertEquals(new BigDecimal("14.21"), resultado);
    }

    @Test
    void debeCalcularDiasReservaAmaluza() {
        BigDecimal resultado = service.calcularDiasReserva(
                new BigDecimal("51.750"),
                new BigDecimal("8.6400"));

        assertEquals(new BigDecimal("5.99"), resultado);
    }

    @Test
    void debeRetornar999CuandoEntradaSuperaSalida() {
        BigDecimal resultado = service.calcularDiasReserva(
                new BigDecimal("122.750"),
                new BigDecimal("-8.6400"));

        assertEquals(new BigDecimal("999.00"), resultado);
    }

    @Test
    void debeRetornar999CuandoCaudalesSonIguales() {
        BigDecimal resultado = service.calcularDiasReserva(
                new BigDecimal("122.750"),
                BigDecimal.ZERO);

        assertEquals(new BigDecimal("999.00"), resultado);
    }

    @Test
    void debeRetornarCeroCuandoNoExisteAguaUtil() {
        BigDecimal resultado = service.calcularDiasReserva(
                BigDecimal.ZERO,
                new BigDecimal("8.6400"));

        assertEquals(new BigDecimal("0.00"), resultado);
    }

    @Test
    void debeRechazarCaudalEntradaNegativo() {
        assertThrows(BusinessValidationException.class,
                () -> service.calcularPerdidaDiaria(
                        new BigDecimal("-1"),
                        new BigDecimal("100")));
    }

    @Test
    void debeRechazarCaudalSalidaNegativo() {
        assertThrows(BusinessValidationException.class,
                () -> service.calcularPerdidaDiaria(
                        new BigDecimal("100"),
                        new BigDecimal("-1")));
    }

    @Test
    void debeRechazarCaudalNulo() {
        assertThrows(BusinessValidationException.class,
                () -> service.calcularPerdidaDiaria(
                        null, BigDecimal.ZERO));
    }

    @Test
    void debeRechazarCaudalConPrecisionInvalida() {
        assertThrows(BusinessValidationException.class,
                () -> service.calcularPerdidaDiaria(
                        new BigDecimal("100.123"),
                        new BigDecimal("200")));
    }

    @Test
    void debeRechazarVolumenUtilNegativo() {
        assertThrows(BusinessValidationException.class,
                () -> service.calcularDiasReserva(
                        new BigDecimal("-1"),
                        new BigDecimal("8.6400")));
    }

    @Test
    void debeRechazarReservaSuperiorAlLimite() {
        assertThrows(BusinessValidationException.class,
                () -> service.calcularDiasReserva(
                        new BigDecimal("310.000"),
                        new BigDecimal("0.000864")));
    }

    @AfterEach
    void limpiarContextoSeguridad() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void debeRegistrarLecturaMazar() {
        autenticarAdministrador();
        prepararMazar();

        LecturaEmbalseRequest request =
                crearSolicitud(1, "2132.50", "100", "200");

        SemaforoResumenDto resultado = comprobarRegistro(
                request, "122.750", "8.6400", "14.21",
                ColorSemaforo.NARANJA, 6, 8);

        assertEquals("Mazar", resultado.nombreEmbalse());
    }

    @Test
    void debeRegistrarLecturaAmaluza() {
        autenticarAdministrador();
        prepararAmaluza();

        LecturaEmbalseRequest request =
                crearSolicitud(2, "1985.50", "100", "200");

        SemaforoResumenDto resultado = comprobarRegistro(
                request, "51.750", "8.6400", "5.99",
                ColorSemaforo.ROJO, 10, 14);

        assertEquals("Amaluza", resultado.nombreEmbalse());
    }

    @Test
    void debeRegistrarEmbalseEnRecuperacion() {
        autenticarAdministrador();
        prepararMazar();

        LecturaEmbalseRequest request =
                crearSolicitud(1, "2132.50", "200", "100");

        SemaforoResumenDto resultado = comprobarRegistro(
                request, "122.750", "-8.6400", "999.00",
                ColorSemaforo.VERDE, 0, 0);

        assertTrue(resultado.mensajeEstado()
                .contains("999 dias"));
    }

    @Test
    void debeRegistrarEmbalseConCaudalesIguales() {
        autenticarAdministrador();
        prepararMazar();

        LecturaEmbalseRequest request =
                crearSolicitud(1, "2132.50", "100", "100");

        comprobarRegistro(
                request, "122.750", "0.0000", "999.00",
                ColorSemaforo.VERDE, 0, 0);
    }

    @Test
    void debeRechazarLecturaDuplicada() {
        autenticarAdministrador();

        LecturaEmbalseRequest request =
                crearSolicitud(1, "2132.50", "100", "200");

        when(embalseRepository.findById(1))
                .thenReturn(Optional.of(mazar));

        when(lecturaEmbalseRepository
                .existsByEmbalseIdAndFecha(1, request.fecha()))
                .thenReturn(true);

        assertThrows(BusinessValidationException.class,
                () -> service.registrarLectura(request));

        verificarQueNoSeGuardoLectura();
        verifyNoInteractions(curvaRepository);
    }

    @Test
    void debeRechazarSolicitudNula() {
        autenticarAdministrador();

        assertThrows(BusinessValidationException.class,
                () -> service.registrarLectura(null));

        verificarQueNoSeGuardoLectura();
    }

    @Test
    void debeRechazarFechaNula() {
        autenticarAdministrador();

        LecturaEmbalseRequest request =
                new LecturaEmbalseRequest(
                        1, null,
                        new BigDecimal("2132.50"),
                        new BigDecimal("100"),
                        new BigDecimal("200"));

        assertThrows(BusinessValidationException.class,
                () -> service.registrarLectura(request));

        verificarQueNoSeGuardoLectura();
    }

    @Test
    void debeRechazarRegistroConCotaFueraDelRango() {
        autenticarAdministrador();

        when(embalseRepository.findById(1))
                .thenReturn(Optional.of(mazar));

        LecturaEmbalseRequest request =
                crearSolicitud(1, "2154", "100", "200");

        assertThrows(BusinessValidationException.class,
                () -> service.registrarLectura(request));

        verificarQueNoSeGuardoLectura();
    }

    @Test
    void debeRechazarRegistroConCotaDeTresDecimales() {
        autenticarAdministrador();

        LecturaEmbalseRequest request =
                crearSolicitud(1, "2132.123", "100", "200");

        assertThrows(BusinessValidationException.class,
                () -> service.registrarLectura(request));

        verificarQueNoSeGuardoLectura();
    }

    @Test
    void debeRechazarRegistroConCaudalNegativo() {
        autenticarAdministrador();

        LecturaEmbalseRequest request =
                crearSolicitud(1, "2132.50", "-100", "200");

        assertThrows(BusinessValidationException.class,
                () -> service.registrarLectura(request));

        verificarQueNoSeGuardoLectura();
    }

    @Test
    void debeRechazarPerdidaDiariaFueraDelLimite() {
        autenticarAdministrador();
        prepararMazar();

        LecturaEmbalseRequest request =
                crearSolicitud(1, "2132.50", "0", "999999.99");

        assertThrows(BusinessValidationException.class,
                () -> service.registrarLectura(request));

        verificarQueNoSeGuardoLectura();
        verifyNoInteractions(semaforoService);
    }

    @Test
    void debeRechazarRegistroSinAutenticacion() {
        SecurityContextHolder.clearContext();

        LecturaEmbalseRequest request =
                crearSolicitud(1, "2132.50", "100", "200");

        assertThrows(AccessDeniedException.class,
                () -> service.registrarLectura(request));

        verifyNoInteractions(usuarioRepository);
        verificarQueNoSeGuardoLectura();
    }

    @Test
    void debeImpedirRegistroAlJefeDePlanta() {
        autenticarUsuario(RolUsuario.JEFE_PLANTA, true);

        LecturaEmbalseRequest request =
                crearSolicitud(1, "2132.50", "100", "200");

        assertThrows(AccessDeniedException.class,
                () -> service.registrarLectura(request));

        verificarQueNoSeGuardoLectura();
    }

    @Test
    void debeImpedirRegistroAlAdministradorInactivo() {
        autenticarUsuario(RolUsuario.ADMIN, false);

        LecturaEmbalseRequest request =
                crearSolicitud(1, "2132.50", "100", "200");

        assertThrows(AccessDeniedException.class,
                () -> service.registrarLectura(request));

        verificarQueNoSeGuardoLectura();
    }

    @Test
    void debeRechazarUsuarioAutenticadoInexistente() {
        establecerAutenticacion(RolUsuario.ADMIN);

        when(usuarioRepository.findByUsername("usuario_prueba"))
                .thenReturn(Optional.empty());

        LecturaEmbalseRequest request =
                crearSolicitud(1, "2132.50", "100", "200");

        assertThrows(AccessDeniedException.class,
                () -> service.registrarLectura(request));

        verificarQueNoSeGuardoLectura();
    }

    @Test
    void debeControlarRestriccionDeBaseDeDatos() {
        autenticarAdministrador();
        prepararMazar();
        prepararRegla("14.21", ColorSemaforo.NARANJA, 6, 8);

        when(lecturaEmbalseRepository
                .saveAndFlush(any(LecturaEmbalse.class)))
                .thenThrow(new DataIntegrityViolationException(
                        "Restriccion de datos"));

        LecturaEmbalseRequest request =
                crearSolicitud(1, "2132.50", "100", "200");

        assertThrows(BusinessValidationException.class,
                () -> service.registrarLectura(request));

        verifyNoInteractions(auditoriaService);
    }

    @Test
    void debePropagarErrorCuandoFallaAuditoria() {
        autenticarAdministrador();
        prepararMazar();
        prepararRegla("14.21", ColorSemaforo.NARANJA, 6, 8);
        simularGuardadoLectura();

        doThrow(new IllegalStateException("Error de auditoria"))
                .when(auditoriaService)
                .registrar(
                        eq(1),
                        eq("CREAR"),
                        eq("LecturaEmbalse"),
                        eq(100L),
                        anyString());

        LecturaEmbalseRequest request =
                crearSolicitud(1, "2132.50", "100", "200");

        assertThrows(IllegalStateException.class,
                () -> service.registrarLectura(request));
    }

    private SemaforoResumenDto comprobarRegistro(
            LecturaEmbalseRequest request,
            String agua, String perdida, String dias,
            ColorSemaforo color, int horasMin, int horasMax) {

        prepararRegla(dias, color, horasMin, horasMax);
        simularGuardadoLectura();

        SemaforoResumenDto resultado =
                service.registrarLectura(request);

        ArgumentCaptor<LecturaEmbalse> captor =
                ArgumentCaptor.forClass(LecturaEmbalse.class);

        verify(lecturaEmbalseRepository)
                .saveAndFlush(captor.capture());

        LecturaEmbalse guardada = captor.getValue();

        assertAll(
                () -> assertEquals(
                        request.embalseId(),
                        guardada.getEmbalse().getId()),
                () -> assertEquals(
                        request.fecha(), guardada.getFecha()),
                () -> assertEquals(
                        request.cotaMsnm(), guardada.getCotaMsnm()),
                () -> assertEquals(
                        request.caudalEntradaM3s(),
                        guardada.getCaudalEntradaM3s()),
                () -> assertEquals(
                        request.caudalSalidaM3s(),
                        guardada.getCaudalSalidaM3s()),
                () -> assertEquals(
                        new BigDecimal(agua),
                        guardada.getAguaUtilHm3()),
                () -> assertEquals(
                        new BigDecimal(perdida),
                        guardada.getPerdidaDiariaHm3()),
                () -> assertEquals(
                        new BigDecimal(dias),
                        guardada.getDiasReserva()),
                () -> assertEquals(
                        color, guardada.getColorSemaforo()),
                () -> assertNotNull(guardada.getRegla()),
                () -> assertTrue(guardada.isLluviaEstimada()),
                () -> assertEquals(
                        new BigDecimal("0.00"),
                        guardada.getLluvia7dMm()),
                () -> assertEquals(
                        new BigDecimal(dias),
                        resultado.diasReserva()),
                () -> assertEquals(color, resultado.color()),
                () -> assertEquals(
                        horasMin, resultado.horasCorteMin()),
                () -> assertEquals(
                        horasMax, resultado.horasCorteMax()),
                () -> assertEquals(
                        "No disponible - Sprint 2",
                        resultado.tendenciaHidrologica())
        );

        verify(auditoriaService).registrar(
                eq(1),
                eq("CREAR"),
                eq("LecturaEmbalse"),
                eq(100L),
                contains(guardada.getEmbalse().getNombre()));

        verifyNoInteractions(openMeteoClient);

        return resultado;
    }

    private void autenticarAdministrador() {
        autenticarUsuario(RolUsuario.ADMIN, true);
    }

    private void autenticarUsuario(
            RolUsuario rol, boolean activo) {

        establecerAutenticacion(rol);

        Usuario usuario = new Usuario();
        usuario.setId(1);
        usuario.setUsername("usuario_prueba");
        usuario.setRol(rol);
        usuario.setActivo(activo);

        when(usuarioRepository.findByUsername("usuario_prueba"))
                .thenReturn(Optional.of(usuario));
    }

    private void establecerAutenticacion(RolUsuario rol) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "usuario_prueba",
                        null,
                        List.of(new SimpleGrantedAuthority(
                                "ROLE_" + rol.name()))));
    }

    private LecturaEmbalseRequest crearSolicitud(
            Integer embalseId, String cota,
            String entrada, String salida) {

        return new LecturaEmbalseRequest(
                embalseId,
                LocalDate.of(2026, 12, 16),
                new BigDecimal(cota),
                new BigDecimal(entrada),
                new BigDecimal(salida));
    }

    private void prepararRegla(
            String dias, ColorSemaforo color,
            int horasMin, int horasMax) {

        ReglaSemaforo regla = new ReglaSemaforo();
        regla.setId(1);
        regla.setColor(color);
        regla.setHorasCorteMin(horasMin);
        regla.setHorasCorteMax(horasMax);

        when(semaforoService.clasificarPorDiasReserva(
                new BigDecimal(dias)))
                .thenReturn(regla);
    }

    private void simularGuardadoLectura() {
        when(lecturaEmbalseRepository
                .saveAndFlush(any(LecturaEmbalse.class)))
                .thenAnswer(invocacion -> {
                    LecturaEmbalse lectura =
                            invocacion.getArgument(0);
                    lectura.setId(100L);
                    return lectura;
                });
    }

    private void verificarQueNoSeGuardoLectura() {
        verify(lecturaEmbalseRepository, never())
                .saveAndFlush(any(LecturaEmbalse.class));

        verifyNoInteractions(auditoriaService);
    }

    private void prepararMazar() {
        when(embalseRepository.findById(1))
                .thenReturn(Optional.of(mazar));

        when(curvaRepository
                .findByEmbalseIdOrderByCotaMsnmAsc(1))
                .thenReturn(List.of(
                        crearPunto(mazar, "2115", "0.000"),
                        crearPunto(mazar, "2120", "28.500"),
                        crearPunto(mazar, "2125", "62.000"),
                        crearPunto(mazar, "2130", "101.000"),
                        crearPunto(mazar, "2135", "144.500"),
                        crearPunto(mazar, "2140", "191.000"),
                        crearPunto(mazar, "2145", "238.500"),
                        crearPunto(mazar, "2150", "284.000"),
                        crearPunto(mazar, "2153", "310.000")));
    }

    private void prepararAmaluza() {
        when(embalseRepository.findById(2))
                .thenReturn(Optional.of(amaluza));

        when(curvaRepository
                .findByEmbalseIdOrderByCotaMsnmAsc(2))
                .thenReturn(List.of(
                        crearPunto(amaluza, "1978", "0.000"),
                        crearPunto(amaluza, "1981", "18.000"),
                        crearPunto(amaluza, "1984", "39.500"),
                        crearPunto(amaluza, "1987", "64.000"),
                        crearPunto(amaluza, "1989", "82.000"),
                        crearPunto(amaluza, "1991", "100.000")));
    }

    private Embalse crearEmbalse(
            Integer id, String nombre,
            String minima, String maxima) {

        Embalse embalse = new Embalse();
        embalse.setId(id);
        embalse.setNombre(nombre);
        embalse.setCotaMinimaMsnm(new BigDecimal(minima));
        embalse.setCotaMaximaMsnm(new BigDecimal(maxima));

        return embalse;
    }

    private CurvaAlturaVolumen crearPunto(
            Embalse embalse, String cota, String volumen) {

        CurvaAlturaVolumen punto = new CurvaAlturaVolumen();
        punto.setEmbalse(embalse);
        punto.setCotaMsnm(new BigDecimal(cota));
        punto.setVolumenHm3(new BigDecimal(volumen));

        return punto;
    }

    private static final String ENCABEZADO_CSV =
            "fecha,cota_msnm,caudal_entrada_m3s,caudal_salida_m3s\n";

    private static final String FILA_MAZAR_CSV =
            "2026-12-10,2132.50,100,200\n";

    @Test
    void debeImportarCsvValidoMazar() {
        autenticarAdministrador();
        prepararMazar();
        prepararRegla("14.21", ColorSemaforo.NARANJA, 6, 8);
        prepararRegla("999.00", ColorSemaforo.VERDE, 0, 0);
        simularGuardadoLectura();

        MockMultipartFile archivo = crearArchivoCsv(
                ENCABEZADO_CSV + FILA_MAZAR_CSV
                        + "2026-12-11,2132.50,200,100\n");

        List<SemaforoResumenDto> resultados =
                service.importarCsv(1, archivo);

        assertEquals(2, resultados.size());
        assertEquals("Mazar", resultados.getFirst().nombreEmbalse());
        assertEquals(new BigDecimal("122.750"),
                resultados.getFirst().aguaUtilHm3());
        assertEquals(new BigDecimal("14.21"),
                resultados.getFirst().diasReserva());
        assertEquals(new BigDecimal("999.00"),
                resultados.getLast().diasReserva());

        ArgumentCaptor<LecturaEmbalse> captor =
                ArgumentCaptor.forClass(LecturaEmbalse.class);

        verify(lecturaEmbalseRepository, times(2))
                .saveAndFlush(captor.capture());

        assertEquals(LocalDate.of(2026, 12, 10),
                captor.getAllValues().getFirst().getFecha());

        assertEquals(LocalDate.of(2026, 12, 11),
                captor.getAllValues().getLast().getFecha());

        verify(auditoriaService, times(2)).registrar(
                eq(1), eq("CREAR"), eq("LecturaEmbalse"),
                anyLong(), contains("Mazar"));

        verifyNoInteractions(openMeteoClient);
    }

    @Test
    void debeImportarCsvValidoAmaluza() {
        autenticarAdministrador();
        prepararAmaluza();
        prepararRegla("5.99", ColorSemaforo.ROJO, 10, 14);
        simularGuardadoLectura();

        MockMultipartFile archivo = crearArchivoCsv(
                ENCABEZADO_CSV
                        + "2026-12-10,1985.50,100,200\n");

        List<SemaforoResumenDto> resultados =
                service.importarCsv(2, archivo);

        assertEquals(1, resultados.size());
        assertEquals("Amaluza", resultados.getFirst().nombreEmbalse());
        assertEquals(new BigDecimal("51.750"),
                resultados.getFirst().aguaUtilHm3());
        assertEquals(new BigDecimal("5.99"),
                resultados.getFirst().diasReserva());
        assertEquals(ColorSemaforo.ROJO,
                resultados.getFirst().color());

        verify(lecturaEmbalseRepository)
                .saveAndFlush(any(LecturaEmbalse.class));

        verify(auditoriaService).registrar(
                eq(1), eq("CREAR"), eq("LecturaEmbalse"),
                anyLong(), contains("Amaluza"));
    }

    @Test
    void debeAceptarCsvConBomUtf8() {
        prepararImportacionMazarValida();

        MockMultipartFile archivo = crearArchivoCsv(
                "\uFEFF" + ENCABEZADO_CSV + FILA_MAZAR_CSV);

        assertEquals(1, service.importarCsv(1, archivo).size());

        verify(lecturaEmbalseRepository)
                .saveAndFlush(any(LecturaEmbalse.class));
    }

    @Test
    void debeAceptarCsvConLineasVacias() {
        prepararImportacionMazarValida();

        MockMultipartFile archivo = crearArchivoCsv(
                ENCABEZADO_CSV + "\n   \n"
                        + FILA_MAZAR_CSV + "\n");

        assertEquals(1, service.importarCsv(1, archivo).size());

        verify(lecturaEmbalseRepository)
                .saveAndFlush(any(LecturaEmbalse.class));
    }

    @Test
    void debeRechazarArchivoCsvNulo() {
        prepararValidacionCsv();

        comprobarCsvRechazado(null, "Debe seleccionar");
    }

    @Test
    void debeRechazarArchivoCsvVacio() {
        prepararValidacionCsv();

        comprobarCsvRechazado(
                crearArchivoCsv(""), "Debe seleccionar");
    }

    @Test
    void debeRechazarExtensionCsvIncorrecta() {
        prepararValidacionCsv();

        MockMultipartFile archivo = new MockMultipartFile(
                "archivo", "lecturas.txt", "text/plain",
                (ENCABEZADO_CSV + FILA_MAZAR_CSV)
                        .getBytes(StandardCharsets.UTF_8));

        comprobarCsvRechazado(archivo, "extension CSV");
    }

    @Test
    void debeRechazarCsvSuperiorAUnMegabyte() {
        prepararValidacionCsv();

        MockMultipartFile archivo = new MockMultipartFile(
                "archivo", "lecturas.csv", "text/csv",
                new byte[1024 * 1024 + 1]);

        comprobarCsvRechazado(archivo, "1 MB");
    }

    @Test
    void debeRechazarEncabezadoCsvIncorrecto() {
        prepararValidacionCsv();

        comprobarCsvRechazado(
                crearArchivoCsv(
                        "fecha,cota,entrada,salida\n" + FILA_MAZAR_CSV),
                "Encabezado CSV incorrecto");
    }

    @Test
    void debeRechazarCsvSinLecturas() {
        prepararValidacionCsv();

        comprobarCsvRechazado(
                crearArchivoCsv(ENCABEZADO_CSV + "\n"),
                "no contiene lecturas");
    }

    @Test
    void debeRechazarCsvConColumnasIncorrectas() {
        prepararValidacionCsv();

        comprobarCsvRechazado(
                crearArchivoCsv(
                        ENCABEZADO_CSV + "2026-12-10,2132.50,100\n"),
                "cuatro columnas");
    }

    @Test
    void debeRechazarCsvConFechaInvalida() {
        prepararValidacionCsv();

        comprobarCsvRechazado(
                crearArchivoCsv(
                        ENCABEZADO_CSV + "2026-02-30,2132.50,100,200\n"),
                "Fecha o valor numerico invalido");
    }

    @Test
    void debeRechazarCsvConValorNumericoInvalido() {
        prepararValidacionCsv();

        comprobarCsvRechazado(
                crearArchivoCsv(
                        ENCABEZADO_CSV + "2026-12-10,abc,100,200\n"),
                "Fecha o valor numerico invalido");
    }

    @Test
    void debeRechazarCsvConFechasDuplicadas() {
        prepararValidacionCsv();

        comprobarCsvRechazado(
                crearArchivoCsv(
                        ENCABEZADO_CSV + FILA_MAZAR_CSV + FILA_MAZAR_CSV),
                "Fecha duplicada en la linea 3");
    }

    @Test
    void debeRechazarCsvConFechaExistenteEnBaseDeDatos() {
        prepararValidacionCsv();

        when(lecturaEmbalseRepository.existsByEmbalseIdAndFecha(
                1, LocalDate.of(2026, 12, 10)))
                .thenReturn(true);

        comprobarCsvRechazado(
                crearArchivoCsv(ENCABEZADO_CSV + FILA_MAZAR_CSV),
                "Ya existe una lectura");
    }

    @Test
    void debeRechazarCsvConCotaFueraDelRango() {
        prepararValidacionCsv();

        comprobarCsvRechazado(
                crearArchivoCsv(
                        ENCABEZADO_CSV + "2026-12-10,2200,100,200\n"),
                "La cota de Mazar debe estar entre");
    }

    @Test
    void debeRechazarCsvConCaudalNegativo() {
        prepararValidacionCsv();

        comprobarCsvRechazado(
                crearArchivoCsv(
                        ENCABEZADO_CSV + "2026-12-10,2132.50,-100,200\n"),
                "El caudal de entrada debe ser mayor o igual a cero");
    }

    @Test
    void debeRechazarCsvConMasDeMilLecturas() {
        prepararValidacionCsv();

        StringBuilder contenido = new StringBuilder(ENCABEZADO_CSV);
        LocalDate fechaInicial = LocalDate.of(2020, 1, 1);

        for (int i = 0; i < 1001; i++) {
            contenido.append(fechaInicial.plusDays(i))
                    .append(",2132.50,100,200\n");
        }

        comprobarCsvRechazado(
                crearArchivoCsv(contenido.toString()),
                "maximo de 1000 lecturas");
    }

    @Test
    void debeImpedirImportacionCsvAlJefeDePlanta() {
        autenticarUsuario(RolUsuario.JEFE_PLANTA, true);

        MockMultipartFile archivo = crearArchivoCsv(
                ENCABEZADO_CSV + FILA_MAZAR_CSV);

        assertThrows(AccessDeniedException.class,
                () -> service.importarCsv(1, archivo));

        verifyNoInteractions(embalseRepository, curvaRepository);
        verificarQueNoSeGuardoLectura();
    }

    private MockMultipartFile crearArchivoCsv(String contenido) {
        return new MockMultipartFile(
                "archivo",
                "lecturas.csv",
                "text/csv",
                contenido.getBytes(StandardCharsets.UTF_8));
    }

    private void prepararValidacionCsv() {
        autenticarAdministrador();

        when(embalseRepository.findById(1))
                .thenReturn(Optional.of(mazar));
    }

    private void prepararImportacionMazarValida() {
        autenticarAdministrador();
        prepararMazar();
        prepararRegla("14.21", ColorSemaforo.NARANJA, 6, 8);
        simularGuardadoLectura();
    }

    private void comprobarCsvRechazado(
            MockMultipartFile archivo, String mensajeEsperado) {

        BusinessValidationException excepcion =
                assertThrows(BusinessValidationException.class,
                        () -> service.importarCsv(1, archivo));

        assertTrue(excepcion.getMessage().contains(mensajeEsperado),
                excepcion.getMessage());

        verificarQueNoSeGuardoLectura();
    }

}
