package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.embalse.ConfiguracionClimaticaDto;
import ec.edu.uce.hydrovolt.dto.embalse.ResultadoMotorSemaforoDto;
import ec.edu.uce.hydrovolt.model.LecturaClimatica;
import ec.edu.uce.hydrovolt.model.LecturaEmbalse;
import ec.edu.uce.hydrovolt.model.enums.ColorSemaforo;
import ec.edu.uce.hydrovolt.model.enums.EstadoVigencia;
import ec.edu.uce.hydrovolt.model.enums.NivelPrecipitacion;
import ec.edu.uce.hydrovolt.model.enums.OrigenClimatico;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class MotorSemaforoTest {

    private static final LocalDateTime AHORA =
            LocalDateTime.of(2026, 12, 30, 12, 0);

    private final ConfiguracionClimaticaDto configuracion =
            new ConfiguracionClimaticaDto(
                    1,
                    new BigDecimal("10.00"),
                    new BigDecimal("30.00"),
                    2,
                    24);

    private final MotorSemaforo motor =
            new MotorSemaforo(
                    new ValidadorVigencia(),
                    new ClasificadorPrecipitacion());

    @ParameterizedTest
    @CsvSource({
        "VERDE, 5.00, AMARILLO",
        "AMARILLO, 5.00, NARANJA",
        "NARANJA, 5.00, ROJO",
        "ROJO, 5.00, ROJO",

        "VERDE, 20.00, VERDE",
        "AMARILLO, 20.00, AMARILLO",
        "NARANJA, 20.00, NARANJA",
        "ROJO, 20.00, ROJO",

        "VERDE, 40.00, VERDE",
        "AMARILLO, 40.00, AMARILLO",
        "NARANJA, 40.00, NARANJA",
        "ROJO, 40.00, ROJO",

        "VERDE, 0.00, AMARILLO",
        "VERDE, 9.99, AMARILLO",
        "VERDE, 10.00, VERDE",
        "VERDE, 29.99, VERDE",
        "VERDE, 30.00, VERDE"
    })
    void debeAplicarMatrizDeDecision(
            ColorSemaforo inicial,
            String lluvia,
            ColorSemaforo esperado) {

        ResultadoMotorSemaforoDto resultado = motor.evaluar(
                hidraulica(inicial),
                climatica(lluvia),
                inicial,
                configuracion,
                AHORA);

        assertEquals(inicial, resultado.colorHidraulico());
        assertEquals(esperado, resultado.colorFinal());
        assertEquals(inicial != esperado,
                resultado.ajusteClimaticoAplicado());
        assertEquals(EstadoVigencia.VIGENTE,
                resultado.vigenciaHidraulica());
        assertEquals(EstadoVigencia.VIGENTE,
                resultado.vigenciaClimatica());
        assertFalse(resultado.lluviaEstimada());
        assertNotNull(resultado.mensaje());
    }

    @Test
    void debeMantenerColorSinClima() {

        ResultadoMotorSemaforoDto resultado = motor.evaluar(
                hidraulica(ColorSemaforo.VERDE),
                null,
                ColorSemaforo.VERDE,
                configuracion,
                AHORA);

        assertEquals(ColorSemaforo.VERDE, resultado.colorFinal());
        assertEquals(EstadoVigencia.NO_DISPONIBLE,
                resultado.vigenciaClimatica());
        assertEquals(NivelPrecipitacion.NO_DISPONIBLE,
                resultado.nivelPrecipitacion());
        assertFalse(resultado.ajusteClimaticoAplicado());
    }

    @Test
    void debeIgnorarClimaDesactualizado() {

        LecturaClimatica clima = climatica("5.00");

        clima.setFechaHora(AHORA.minusHours(25));
        clima.setFechaOrigenMasAntigua(AHORA.minusHours(25));

        ResultadoMotorSemaforoDto resultado = motor.evaluar(
                hidraulica(ColorSemaforo.VERDE),
                clima,
                ColorSemaforo.VERDE,
                configuracion,
                AHORA);

        assertEquals(ColorSemaforo.VERDE, resultado.colorFinal());
        assertEquals(EstadoVigencia.DESACTUALIZADA,
                resultado.vigenciaClimatica());
        assertFalse(resultado.ajusteClimaticoAplicado());
    }

    @Test
    void debeMantenerColorHidraulicoHistorico() {

        LecturaEmbalse lectura = hidraulica(ColorSemaforo.NARANJA);

        lectura.setFecha(AHORA.toLocalDate().minusDays(14));

        ResultadoMotorSemaforoDto resultado = motor.evaluar(
                lectura,
                climatica("5.00"),
                ColorSemaforo.NARANJA,
                configuracion,
                AHORA);

        assertEquals(ColorSemaforo.NARANJA, resultado.colorFinal());
        assertEquals(EstadoVigencia.DESACTUALIZADA,
                resultado.vigenciaHidraulica());
        assertFalse(resultado.ajusteClimaticoAplicado());
        assertTrue(resultado.mensaje().contains("referencial"));
    }

    @Test
    void noDebeAsignarColorSinLecturaHidraulica() {

        ResultadoMotorSemaforoDto resultado = motor.evaluar(
                null,
                climatica("5.00"),
                null,
                configuracion,
                AHORA);

        assertNull(resultado.colorFinal());
        assertEquals(EstadoVigencia.NO_DISPONIBLE,
                resultado.vigenciaHidraulica());
        assertFalse(resultado.ajusteClimaticoAplicado());
    }

    @Test
    void noDebeAsignarColorConReservaNegativa() {

        LecturaEmbalse lectura = hidraulica(ColorSemaforo.VERDE);

        lectura.setDiasReserva(new BigDecimal("-1.00"));

        ResultadoMotorSemaforoDto resultado = motor.evaluar(
                lectura,
                climatica("5.00"),
                ColorSemaforo.VERDE,
                configuracion,
                AHORA);

        assertNull(resultado.colorFinal());
        assertEquals(EstadoVigencia.INVALIDA,
                resultado.vigenciaHidraulica());
    }

    @Test
    void debeUtilizarRespaldoHistoricoVigente() {

        LecturaClimatica clima = climatica("5.00");

        clima.setOrigen(OrigenClimatico.RESPALDO_HISTORICO);
        clima.setEstimada(true);
        clima.setFechaOrigenMasAntigua(AHORA.minusHours(12));

        ResultadoMotorSemaforoDto resultado = motor.evaluar(
                hidraulica(ColorSemaforo.VERDE),
                clima,
                ColorSemaforo.VERDE,
                configuracion,
                AHORA);

        assertEquals(ColorSemaforo.AMARILLO, resultado.colorFinal());
        assertTrue(resultado.lluviaEstimada());
        assertTrue(resultado.ajusteClimaticoAplicado());
        assertTrue(resultado.mensaje().contains("estimacion"));
    }

    @Test
    void debeIgnorarRespaldoSinTrazabilidad() {

        LecturaClimatica clima = climatica("5.00");

        clima.setOrigen(OrigenClimatico.RESPALDO_HISTORICO);
        clima.setEstimada(true);
        clima.setFechaOrigenMasAntigua(null);

        ResultadoMotorSemaforoDto resultado = motor.evaluar(
                hidraulica(ColorSemaforo.VERDE),
                clima,
                ColorSemaforo.VERDE,
                configuracion,
                AHORA);

        assertEquals(ColorSemaforo.VERDE, resultado.colorFinal());
        assertEquals(EstadoVigencia.NO_DISPONIBLE,
                resultado.vigenciaClimatica());
        assertFalse(resultado.ajusteClimaticoAplicado());
    }

    @Test
    void debeIgnorarRespaldoConOrigenAntiguo() {

        LecturaClimatica clima = climatica("5.00");

        clima.setOrigen(OrigenClimatico.RESPALDO_HISTORICO);
        clima.setEstimada(true);
        clima.setFechaOrigenMasAntigua(AHORA.minusHours(25));

        ResultadoMotorSemaforoDto resultado = motor.evaluar(
                hidraulica(ColorSemaforo.VERDE),
                clima,
                ColorSemaforo.VERDE,
                configuracion,
                AHORA);

        assertEquals(ColorSemaforo.VERDE, resultado.colorFinal());
        assertEquals(EstadoVigencia.DESACTUALIZADA,
                resultado.vigenciaClimatica());
        assertFalse(resultado.ajusteClimaticoAplicado());
    }

    @Test
    void noDebeInterpretarSinHistorialComoLluviaBaja() {

        LecturaClimatica clima = climatica("0.00");

        clima.setOrigen(OrigenClimatico.SIN_HISTORIAL);
        clima.setEstimada(true);
        clima.setFechaOrigenMasAntigua(null);

        ResultadoMotorSemaforoDto resultado = motor.evaluar(
                hidraulica(ColorSemaforo.VERDE),
                clima,
                ColorSemaforo.VERDE,
                configuracion,
                AHORA);

        assertEquals(ColorSemaforo.VERDE, resultado.colorFinal());
        assertEquals(NivelPrecipitacion.NO_DISPONIBLE,
                resultado.nivelPrecipitacion());
        assertFalse(resultado.ajusteClimaticoAplicado());
    }

    @Test
    void debeRechazarFechaReferenciaNula() {

        assertThrows(IllegalArgumentException.class,
                () -> motor.evaluar(
                        hidraulica(ColorSemaforo.VERDE),
                        climatica("5.00"),
                        ColorSemaforo.VERDE,
                        configuracion,
                        null));
    }

    private LecturaEmbalse hidraulica(ColorSemaforo color) {

        LecturaEmbalse lectura = new LecturaEmbalse();

        lectura.setFecha(AHORA.toLocalDate());

        String dias = switch (color) {
            case VERDE -> "30.00";
            case AMARILLO -> "20.00";
            case NARANJA -> "10.00";
            case ROJO -> "5.00";
        };

        lectura.setDiasReserva(new BigDecimal(dias));

        return lectura;
    }

    private LecturaClimatica climatica(String lluvia) {

        LecturaClimatica lectura = new LecturaClimatica();

        lectura.setLluvia7dMm(new BigDecimal(lluvia));
        lectura.setFechaHora(AHORA.minusHours(1));
        lectura.setFechaOrigenMasAntigua(AHORA.minusHours(1));
        lectura.setOrigen(OrigenClimatico.OPEN_METEO);
        lectura.setEstimada(false);

        return lectura;
    }
}