package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.embalse.ConfiguracionClimaticaDto;
import ec.edu.uce.hydrovolt.model.LecturaClimatica;
import ec.edu.uce.hydrovolt.model.LecturaEmbalse;
import ec.edu.uce.hydrovolt.model.enums.EstadoVigencia;
import ec.edu.uce.hydrovolt.model.enums.OrigenClimatico;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidadorVigenciaTest {

    private static final LocalDate FECHA =
            LocalDate.of(2026, 12, 30);

    private static final LocalDateTime AHORA =
            FECHA.atTime(12, 0);

    private static final ConfiguracionClimaticaDto CONFIG =
            crearConfiguracion(2, 24);

    private final ValidadorVigencia validador =
            new ValidadorVigencia();

    // Pruebas de vigencia hidraulica

    @Test
    @DisplayName("CP-VH01 - Lectura inexistente")
    void lecturaHidraulicaInexistente() {
        comprobarHidraulica(
                null, EstadoVigencia.NO_DISPONIBLE);
    }

    @Test
    @DisplayName("CP-VH02 - Lectura sin fecha")
    void lecturaHidraulicaSinFecha() {
        comprobarHidraulica(
                crearHidraulica(null),
                EstadoVigencia.INVALIDA);
    }

    @Test
    @DisplayName("CP-VH03 - Fecha futura")
    void lecturaHidraulicaFutura() {
        comprobarHidraulica(
                crearHidraulica(FECHA.plusDays(1)),
                EstadoVigencia.INVALIDA);
    }

    @Test
    @DisplayName("CP-VH04 - Lectura del dia actual")
    void lecturaHidraulicaActual() {
        comprobarHidraulica(
                crearHidraulica(FECHA),
                EstadoVigencia.VIGENTE);
    }

    @Test
    @DisplayName("CP-VH05 - Antiguedad de un dia")
    void lecturaHidraulicaUnDia() {
        comprobarHidraulica(
                crearHidraulica(FECHA.minusDays(1)),
                EstadoVigencia.VIGENTE);
    }

    @Test
    @DisplayName("CP-VH06 - Limite exacto de dos dias")
    void lecturaHidraulicaEnLimite() {
        comprobarHidraulica(
                crearHidraulica(FECHA.minusDays(2)),
                EstadoVigencia.VIGENTE);
    }

    @Test
    @DisplayName("CP-VH07 - Antiguedad de tres dias")
    void lecturaHidraulicaTresDias() {
        comprobarHidraulica(
                crearHidraulica(FECHA.minusDays(3)),
                EstadoVigencia.DESACTUALIZADA);
    }

    @Test
    @DisplayName("CP-VH08 - Antiguedad de catorce dias")
    void lecturaHidraulicaAntigua() {
        comprobarHidraulica(
                crearHidraulica(FECHA.minusDays(14)),
                EstadoVigencia.DESACTUALIZADA);
    }

    @Test
    @DisplayName("CP-VH09 - Limite configurable")
    void vigenciaHidraulicaConfigurable() {
        assertEquals(
                EstadoVigencia.VIGENTE,
                validador.validarHidraulica(
                        crearHidraulica(FECHA.minusDays(5)),
                        crearConfiguracion(5, 24),
                        FECHA));
    }

    // Pruebas de vigencia climatica

    @Test
    @DisplayName("CP-VC01 - Lectura inexistente")
    void lecturaClimaticaInexistente() {
        comprobarClimatica(
                null, EstadoVigencia.NO_DISPONIBLE);
    }

    @Test
    @DisplayName("CP-VC02 - Origen inexistente")
    void lecturaClimaticaSinOrigen() {
        comprobarClimatica(
                crearClimatica(null, AHORA, AHORA),
                EstadoVigencia.INVALIDA);
    }

    @Test
    @DisplayName("CP-VC03 - Fecha de registro inexistente")
    void lecturaClimaticaSinFecha() {
        comprobarClimatica(
                crearClimatica(
                        OrigenClimatico.OPEN_METEO,
                        null, AHORA),
                EstadoVigencia.INVALIDA);
    }

    @Test
    @DisplayName("CP-VC04 - Fecha futura")
    void lecturaClimaticaFutura() {
        LocalDateTime futura = AHORA.plusHours(1);

        comprobarClimatica(
                crearClimatica(
                        OrigenClimatico.OPEN_METEO,
                        futura, futura),
                EstadoVigencia.INVALIDA);
    }

    @Test
    @DisplayName("CP-VC05 - Sin historial")
    void lecturaSinHistorial() {
        comprobarClimatica(
                crearClimatica(
                        OrigenClimatico.SIN_HISTORIAL,
                        AHORA, null),
                EstadoVigencia.NO_DISPONIBLE);
    }

    @Test
    @DisplayName("CP-VC06 - Sin historial con origen temporal")
    void lecturaSinHistorialInconsistente() {
        comprobarClimatica(
                crearClimatica(
                        OrigenClimatico.SIN_HISTORIAL,
                        AHORA, AHORA),
                EstadoVigencia.INVALIDA);
    }

    @Test
    @DisplayName("CP-VC07 - Respaldo sin trazabilidad")
    void respaldoSinTrazabilidad() {
        comprobarClimatica(
                crearClimatica(
                        OrigenClimatico.RESPALDO_HISTORICO,
                        AHORA, null),
                EstadoVigencia.NO_DISPONIBLE);
    }

    @Test
    @DisplayName("CP-VC08 - Pronostico directo sin fecha de origen")
    void pronosticoDirectoSinFechaOrigen() {
        comprobarClimatica(
                crearClimatica(
                        OrigenClimatico.OPEN_METEO,
                        AHORA, null),
                EstadoVigencia.INVALIDA);
    }

    @Test
    @DisplayName("CP-VC09 - Origen posterior al registro")
    void origenPosteriorAlRegistro() {
        comprobarClimatica(
                crearClimatica(
                        OrigenClimatico.RESPALDO_HISTORICO,
                        AHORA.minusHours(2),
                        AHORA.minusHours(1)),
                EstadoVigencia.INVALIDA);
    }

    @Test
    @DisplayName("CP-VC10 - Fechas directas inconsistentes")
    void pronosticoDirectoInconsistente() {
        comprobarClimatica(
                crearClimatica(
                        OrigenClimatico.OPEN_METEO,
                        AHORA, AHORA.minusHours(1)),
                EstadoVigencia.INVALIDA);
    }

    @Test
    @DisplayName("CP-VC11 - Pronostico recien obtenido")
    void pronosticoActual() {
        comprobarClimatica(
                crearDirecta(AHORA),
                EstadoVigencia.VIGENTE);
    }

    @Test
    @DisplayName("CP-VC12 - Antes del limite")
    void pronosticoAntesDelLimite() {
        comprobarClimatica(
                crearDirecta(
                        AHORA.minusHours(23).minusMinutes(59)),
                EstadoVigencia.VIGENTE);
    }

    @Test
    @DisplayName("CP-VC13 - Limite exacto de 24 horas")
    void pronosticoEnLimite() {
        comprobarClimatica(
                crearDirecta(AHORA.minusHours(24)),
                EstadoVigencia.VIGENTE);
    }

    @Test
    @DisplayName("CP-VC14 - Limite superado por un segundo")
    void pronosticoFueraDelLimite() {
        comprobarClimatica(
                crearDirecta(
                        AHORA.minusHours(24).minusSeconds(1)),
                EstadoVigencia.DESACTUALIZADA);
    }

    @Test
    @DisplayName("CP-VC15 - Respaldo vigente")
    void respaldoVigente() {
        comprobarClimatica(
                crearClimatica(
                        OrigenClimatico.RESPALDO_HISTORICO,
                        AHORA, AHORA.minusHours(12)),
                EstadoVigencia.VIGENTE);
    }

    @Test
    @DisplayName("CP-VC16 - Respaldo nuevo con datos antiguos")
    void respaldoDesactualizado() {
        comprobarClimatica(
                crearClimatica(
                        OrigenClimatico.RESPALDO_HISTORICO,
                        AHORA, AHORA.minusHours(48)),
                EstadoVigencia.DESACTUALIZADA);
    }

    @Test
    @DisplayName("CP-VC17 - Vigencia configurable")
    void vigenciaClimaticaConfigurable() {
        assertEquals(
                EstadoVigencia.VIGENTE,
                validador.validarClimatica(
                        crearDirecta(AHORA.minusHours(48)),
                        crearConfiguracion(2, 48),
                        AHORA));
    }

    // Pruebas de configuracion invalida

    @Test
    @DisplayName("CP-VG01 - Configuracion inexistente")
    void configuracionInexistente() {
        comprobarConfiguracionInvalida(null);
    }

    @Test
    @DisplayName("CP-VG02 - Vigencia hidraulica nula")
    void vigenciaHidraulicaNula() {
        comprobarConfiguracionInvalida(
                crearConfiguracion(null, 24));
    }

    @Test
    @DisplayName("CP-VG03 - Vigencia climatica nula")
    void vigenciaClimaticaNula() {
        comprobarConfiguracionInvalida(
                crearConfiguracion(2, null));
    }

    @Test
    @DisplayName("CP-VG04 - Vigencia hidraulica cero")
    void vigenciaHidraulicaCero() {
        comprobarConfiguracionInvalida(
                crearConfiguracion(0, 24));
    }

    @Test
    @DisplayName("CP-VG05 - Vigencia climatica negativa")
    void vigenciaClimaticaNegativa() {
        comprobarConfiguracionInvalida(
                crearConfiguracion(2, -1));
    }

    @Test
    @DisplayName("CP-VG06 - Referencia hidraulica nula")
    void referenciaHidraulicaNula() {
        assertThrows(
                IllegalArgumentException.class,
                () -> validador.validarHidraulica(
                        crearHidraulica(FECHA),
                        CONFIG, null));
    }

    @Test
    @DisplayName("CP-VG07 - Referencia climatica nula")
    void referenciaClimaticaNula() {
        assertThrows(
                IllegalArgumentException.class,
                () -> validador.validarClimatica(
                        crearDirecta(AHORA),
                        CONFIG, null));
    }

    // Metodos auxiliares

    private void comprobarHidraulica(
            LecturaEmbalse lectura,
            EstadoVigencia esperado) {

        EstadoVigencia resultado =
                validador.validarHidraulica(
                        lectura, CONFIG, FECHA);

        assertEquals(esperado, resultado);

        System.out.println(
                "Vigencia hidraulica: " + resultado);
    }

    private void comprobarClimatica(
            LecturaClimatica lectura,
            EstadoVigencia esperado) {

        EstadoVigencia resultado =
                validador.validarClimatica(
                        lectura, CONFIG, AHORA);

        assertEquals(esperado, resultado);

        System.out.println(
                "Vigencia climatica: " + resultado);
    }

    private void comprobarConfiguracionInvalida(
            ConfiguracionClimaticaDto configuracion) {

        assertThrows(
                IllegalArgumentException.class,
                () -> validador.validarHidraulica(
                        crearHidraulica(FECHA),
                        configuracion, FECHA));

        assertThrows(
                IllegalArgumentException.class,
                () -> validador.validarClimatica(
                        crearDirecta(AHORA),
                        configuracion, AHORA));
    }

    private static ConfiguracionClimaticaDto crearConfiguracion(
            Integer dias, Integer horas) {

        return new ConfiguracionClimaticaDto(
                1,
                new BigDecimal("10.00"),
                new BigDecimal("30.00"),
                dias,
                horas);
    }

    private LecturaEmbalse crearHidraulica(
            LocalDate fecha) {

        LecturaEmbalse lectura = new LecturaEmbalse();
        lectura.setFecha(fecha);

        return lectura;
    }

    private LecturaClimatica crearDirecta(
            LocalDateTime fecha) {

        return crearClimatica(
                OrigenClimatico.OPEN_METEO,
                fecha, fecha);
    }

    private LecturaClimatica crearClimatica(
            OrigenClimatico origen,
            LocalDateTime fechaRegistro,
            LocalDateTime fechaOrigen) {

        LecturaClimatica lectura =
                new LecturaClimatica();

        lectura.setOrigen(origen);
        lectura.setFechaHora(fechaRegistro);
        lectura.setFechaOrigenMasAntigua(fechaOrigen);

        lectura.setEstimada(
                origen != OrigenClimatico.OPEN_METEO);

        lectura.setLluvia7dMm(
                origen == OrigenClimatico.SIN_HISTORIAL
                        ? BigDecimal.ZERO
                        : new BigDecimal("47.10"));

        return lectura;
    }
}
