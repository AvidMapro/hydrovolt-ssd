package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.embalse.ConfiguracionClimaticaDto;
import ec.edu.uce.hydrovolt.dto.embalse.SemaforoResumenDto;
import ec.edu.uce.hydrovolt.model.Embalse;
import ec.edu.uce.hydrovolt.model.LecturaClimatica;
import ec.edu.uce.hydrovolt.model.LecturaEmbalse;
import ec.edu.uce.hydrovolt.model.ReglaSemaforo;
import ec.edu.uce.hydrovolt.model.enums.ColorSemaforo;
import ec.edu.uce.hydrovolt.model.enums.OrigenClimatico;
import ec.edu.uce.hydrovolt.repository.EmbalseRepository;
import ec.edu.uce.hydrovolt.repository.LecturaClimaticaRepository;
import ec.edu.uce.hydrovolt.repository.LecturaEmbalseRepository;
import ec.edu.uce.hydrovolt.repository.ReglaSemaforoRepository;
import ec.edu.uce.hydrovolt.service.ConfiguracionClimaticaService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SemaforoResumenTest {

    @Mock
    private ReglaSemaforoRepository reglas;

    @Mock
    private EmbalseRepository embalses;

    @Mock
    private LecturaEmbalseRepository hidraulicas;

    @Mock
    private LecturaClimaticaRepository climaticas;

    @Mock
    private ConfiguracionClimaticaService configuracion;

    private SemaforoServiceImpl servicio;
    private LocalDateTime ahora;
    private Embalse mazar;

    @BeforeEach
    void preparar() {

        ahora = LocalDateTime.now(
                ZoneId.of("America/Guayaquil"));

        mazar = new Embalse();
        mazar.setId(1);
        mazar.setNombre("Mazar");

        MotorSemaforo motor = new MotorSemaforo(
                new ValidadorVigencia(),
                new ClasificadorPrecipitacion());

        servicio = new SemaforoServiceImpl(
                reglas,
                embalses,
                hidraulicas,
                climaticas,
                configuracion,
                motor);

        when(configuracion.obtenerConfiguracion())
                .thenReturn(new ConfiguracionClimaticaDto(
                        1,
                        new BigDecimal("10.00"),
                        new BigDecimal("30.00"),
                        2,
                        24));

        when(reglas.findAllByOrderByDiasMinDesc())
                .thenReturn(List.of(
                        regla(ColorSemaforo.VERDE, "25.01", null, 0, 0),
                        regla(ColorSemaforo.AMARILLO, "15.00", "25.00", 3, 4),
                        regla(ColorSemaforo.NARANJA, "8.00", "14.99", 6, 8),
                        regla(ColorSemaforo.ROJO, "0.00", "7.99", 10, 14)));
    }

    @ParameterizedTest
    @CsvSource({
        "30.00, 5.00, AMARILLO, 3, 4",
        "20.00, 5.00, NARANJA, 6, 8",
        "10.00, 5.00, ROJO, 10, 14",
        "5.00, 5.00, ROJO, 10, 14",
        "30.00, 40.00, VERDE, 0, 0"
    })
    void debeConstruirResumenConCruceClimatico(
            String dias,
            String lluvia,
            ColorSemaforo color,
            int horasMin,
            int horasMax) {

        prepararLecturas(
                hidraulica(dias, ColorSemaforo.VERDE),
                clima(lluvia));

        SemaforoResumenDto resumen = obtenerResumen();

        assertEquals(1, resumen.embalseId());
        assertEquals("Mazar", resumen.nombreEmbalse());
        assertEquals(color, resumen.color());
        assertEquals(horasMin, resumen.horasCorteMin());
        assertEquals(horasMax, resumen.horasCorteMax());
        assertEquals(new BigDecimal(lluvia), resumen.lluvia7dMm());
        assertFalse(resumen.lluviaEstimada());
        assertNotNull(resumen.mensajeEstado());
    }

    @Test
    void debeConservarColorHistorico() {

        LecturaEmbalse lectura =
                hidraulica("14.21", ColorSemaforo.NARANJA);

        lectura.setFecha(ahora.toLocalDate().minusDays(14));

        prepararLecturas(lectura, clima("5.00"));

        SemaforoResumenDto resumen = obtenerResumen();

        assertEquals(ColorSemaforo.NARANJA, resumen.color());
        assertNull(resumen.horasCorteMin());
        assertNull(resumen.horasCorteMax());
        assertTrue(resumen.mensajeEstado().contains("referencial"));
    }

    @Test
    void debeConsultarSinInformacionClimatica() {

        prepararLecturas(
                hidraulica("30.00", ColorSemaforo.VERDE),
                null);

        SemaforoResumenDto resumen = obtenerResumen();

        assertEquals(ColorSemaforo.VERDE, resumen.color());
        assertNull(resumen.lluvia7dMm());
        assertEquals("NO_DISPONIBLE", resumen.tendenciaHidrologica());
    }

    @Test
    void debeConsultarSinInformacionHidraulica() {

        prepararLecturas(null, clima("5.00"));

        SemaforoResumenDto resumen = obtenerResumen();

        assertNull(resumen.color());
        assertNull(resumen.diasReserva());
        assertNull(resumen.fechaUltimaLectura());
        assertNull(resumen.horasCorteMin());
        assertNull(resumen.horasCorteMax());
    }

    @Test
    void debeMostrarRespaldoEstimadoVigente() {

        LecturaClimatica lectura = clima("5.00");

        lectura.setOrigen(OrigenClimatico.RESPALDO_HISTORICO);
        lectura.setEstimada(true);
        lectura.setFechaOrigenMasAntigua(ahora.minusHours(12));

        prepararLecturas(
                hidraulica("30.00", ColorSemaforo.VERDE),
                lectura);

        SemaforoResumenDto resumen = obtenerResumen();

        assertEquals(ColorSemaforo.AMARILLO, resumen.color());
        assertTrue(resumen.lluviaEstimada());
        assertEquals("ESTIMADO - BAJA", resumen.tendenciaHidrologica());
    }

    @Test
    void debeIgnorarRespaldoDesactualizado() {

        LecturaClimatica lectura = clima("5.00");

        lectura.setOrigen(OrigenClimatico.RESPALDO_HISTORICO);
        lectura.setEstimada(true);
        lectura.setFechaOrigenMasAntigua(ahora.minusHours(25));

        prepararLecturas(
                hidraulica("30.00", ColorSemaforo.VERDE),
                lectura);

        SemaforoResumenDto resumen = obtenerResumen();

        assertEquals(ColorSemaforo.VERDE, resumen.color());
        assertNull(resumen.lluvia7dMm());
        assertEquals("DESACTUALIZADA", resumen.tendenciaHidrologica());
    }

    @Test
    void debeConsultarSinEmbalsesRegistrados() {

        when(embalses.findAll()).thenReturn(List.of());

        assertTrue(servicio.obtenerEstadoActualEmbalses().isEmpty());

        verifyNoInteractions(hidraulicas, climaticas);
    }

    @Test
    void debeOrdenarEmbalsesPorNombre() {

        Embalse amaluza = new Embalse();
        amaluza.setId(2);
        amaluza.setNombre("Amaluza");

        when(embalses.findAll())
                .thenReturn(List.of(mazar, amaluza));

        List<SemaforoResumenDto> resumenes =
                servicio.obtenerEstadoActualEmbalses();

        assertEquals(2, resumenes.size());
        assertEquals("Amaluza", resumenes.get(0).nombreEmbalse());
        assertEquals("Mazar", resumenes.get(1).nombreEmbalse());
    }

    private void prepararLecturas(
            LecturaEmbalse hidraulica,
            LecturaClimatica climatica) {

        when(embalses.findAll()).thenReturn(List.of(mazar));

        when(hidraulicas.findTopByEmbalseIdOrderByFechaDesc(1))
                .thenReturn(Optional.ofNullable(hidraulica));

        when(climaticas.findTopByEmbalseIdOrderByFechaHoraDescIdDesc(1))
                .thenReturn(Optional.ofNullable(climatica));
    }

    private SemaforoResumenDto obtenerResumen() {

        List<SemaforoResumenDto> resultado =
                servicio.obtenerEstadoActualEmbalses();

        assertEquals(1, resultado.size());

        return resultado.get(0);
    }

    private LecturaEmbalse hidraulica(
            String dias,
            ColorSemaforo color) {

        LecturaEmbalse lectura = new LecturaEmbalse();

        lectura.setEmbalse(mazar);
        lectura.setFecha(ahora.toLocalDate());
        lectura.setDiasReserva(new BigDecimal(dias));
        lectura.setColorSemaforo(color);
        lectura.setCotaMsnm(new BigDecimal("2130.00"));
        lectura.setAguaUtilHm3(new BigDecimal("100.00"));
        lectura.setPerdidaDiariaHm3(new BigDecimal("5.00"));

        return lectura;
    }

    private LecturaClimatica clima(String lluvia) {

        LecturaClimatica lectura = new LecturaClimatica();

        lectura.setEmbalse(mazar);
        lectura.setFechaHora(ahora.minusHours(1));
        lectura.setFechaOrigenMasAntigua(ahora.minusHours(1));
        lectura.setLluvia7dMm(new BigDecimal(lluvia));
        lectura.setOrigen(OrigenClimatico.OPEN_METEO);
        lectura.setEstimada(false);

        return lectura;
    }

    private ReglaSemaforo regla(
            ColorSemaforo color,
            String minimo,
            String maximo,
            int horasMin,
            int horasMax) {

        ReglaSemaforo regla = new ReglaSemaforo();

        regla.setColor(color);
        regla.setDiasMin(new BigDecimal(minimo));
        regla.setDiasMax(maximo == null ? null : new BigDecimal(maximo));
        regla.setHorasCorteMin(horasMin);
        regla.setHorasCorteMax(horasMax);

        return regla;
    }
}