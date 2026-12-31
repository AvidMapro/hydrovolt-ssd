package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.embalse.ConfiguracionClimaticaDto;
import ec.edu.uce.hydrovolt.exception.BusinessValidationException;
import ec.edu.uce.hydrovolt.model.LecturaClimatica;
import ec.edu.uce.hydrovolt.model.enums.NivelPrecipitacion;
import ec.edu.uce.hydrovolt.model.enums.OrigenClimatico;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ClasificadorPrecipitacionTest {

    private final ClasificadorPrecipitacion clasificador =
            new ClasificadorPrecipitacion();

    private final ConfiguracionClimaticaDto configuracion =
            crearConfiguracion("10.00", "30.00");

    @ParameterizedTest(name = "{0}: {1} mm debe ser {2}")
    @CsvSource({
            "CP-CP01, 0.00, BAJA",
            "CP-CP02, 5.00, BAJA",
            "CP-CP03, 9.99, BAJA",
            "CP-CP04, 10.00, MEDIA",
            "CP-CP05, 20.00, MEDIA",
            "CP-CP06, 29.99, MEDIA",
            "CP-CP07, 30.00, ALTA",
            "CP-CP08, 47.10, ALTA",
            "CP-CP09, 77.50, ALTA"
    })
    void debeClasificarPronosticoOpenMeteo(
            String caso,
            String lluvia,
            NivelPrecipitacion esperado
    ) {
        var lectura = crearLectura(
                lluvia,
                OrigenClimatico.OPEN_METEO
        );

        assertThat(clasificador.clasificar(
                lectura, configuracion))
                .isEqualTo(esperado);
    }

    @ParameterizedTest(name = "{0}: Respaldo {1} mm debe ser {2}")
    @CsvSource({
            "CP-CP10, 5.00, BAJA",
            "CP-CP11, 20.00, MEDIA",
            "CP-CP12, 60.00, ALTA"
    })
    void debeClasificarRespaldoHistorico(
            String caso,
            String lluvia,
            NivelPrecipitacion esperado
    ) {
        var lectura = crearLectura(
                lluvia,
                OrigenClimatico.RESPALDO_HISTORICO
        );

        assertThat(lectura.isEstimada()).isTrue();

        assertThat(clasificador.clasificar(
                lectura, configuracion))
                .isEqualTo(esperado);
    }

    @Test
    @DisplayName("CP-CP13: Sin historial")
    void debeIdentificarAusenciaDeHistorial() {

        var lectura = crearLectura(
                "0.00",
                OrigenClimatico.SIN_HISTORIAL
        );

        verificarNoDisponible(lectura);
    }

    @Test
    @DisplayName("CP-CP14: Lectura inexistente")
    void debeIdentificarLecturaInexistente() {

        verificarNoDisponible(null);
    }

    @Test
    @DisplayName("CP-CP15: Origen nulo")
    void debeIdentificarOrigenNulo() {

        var lectura = crearLectura("20.00", null);

        verificarNoDisponible(lectura);
    }

    @Test
    @DisplayName("CP-CP16: Precipitacion nula")
    void debeIdentificarPrecipitacionNula() {

        var lectura = crearLectura(
                null,
                OrigenClimatico.OPEN_METEO
        );

        verificarNoDisponible(lectura);
    }

    @Test
    @DisplayName("CP-CP17: Precipitacion negativa")
    void debeIdentificarPrecipitacionNegativa() {

        var lectura = crearLectura(
                "-1.00",
                OrigenClimatico.OPEN_METEO
        );

        verificarNoDisponible(lectura);
    }

    @Test
    @DisplayName("CP-CP18: Utilizar umbrales personalizados")
    void debeUtilizarUmbralesPersonalizados() {

        var personalizada =
                crearConfiguracion("15.00", "40.00");

        var lectura = crearLectura(
                "12.00",
                OrigenClimatico.OPEN_METEO
        );

        assertThat(clasificador.clasificar(
                lectura, configuracion))
                .isEqualTo(NivelPrecipitacion.MEDIA);

        assertThat(clasificador.clasificar(
                lectura, personalizada))
                .isEqualTo(NivelPrecipitacion.BAJA);

        lectura.setLluvia7dMm(new BigDecimal("35.00"));

        assertThat(clasificador.clasificar(
                lectura, configuracion))
                .isEqualTo(NivelPrecipitacion.ALTA);

        assertThat(clasificador.clasificar(
                lectura, personalizada))
                .isEqualTo(NivelPrecipitacion.MEDIA);
    }

    @Test
    @DisplayName("CP-CP19: Configuracion nula")
    void debeRechazarConfiguracionNula() {

        verificarConfiguracionInvalida(
                null,
                "obligatorios"
        );
    }

    @Test
    @DisplayName("CP-CP20: Umbral bajo nulo")
    void debeRechazarUmbralBajoNulo() {

        verificarConfiguracionInvalida(
                crearConfiguracion(null, "30.00"),
                "obligatorios"
        );
    }

    @Test
    @DisplayName("CP-CP21: Umbral alto nulo")
    void debeRechazarUmbralAltoNulo() {

        verificarConfiguracionInvalida(
                crearConfiguracion("10.00", null),
                "obligatorios"
        );
    }

    @Test
    @DisplayName("CP-CP22: Umbral bajo negativo")
    void debeRechazarUmbralBajoNegativo() {

        verificarConfiguracionInvalida(
                crearConfiguracion("-1.00", "30.00"),
                "no son validos"
        );
    }

    @Test
    @DisplayName("CP-CP23: Umbrales iguales")
    void debeRechazarUmbralesIguales() {

        verificarConfiguracionInvalida(
                crearConfiguracion("20.00", "20.0"),
                "no son validos"
        );
    }

    @Test
    @DisplayName("CP-CP24: Umbrales invertidos")
    void debeRechazarUmbralesInvertidos() {

        verificarConfiguracionInvalida(
                crearConfiguracion("40.00", "20.00"),
                "no son validos"
        );
    }

    @Test
    @DisplayName("CP-CP25: Umbrales minimos validos")
    void debeAceptarUmbralesMinimos() {

        var minima =
                crearConfiguracion("0.00", "0.01");

        var lectura = crearLectura(
                "0.00",
                OrigenClimatico.OPEN_METEO
        );

        assertThat(clasificador.clasificar(
                lectura, minima))
                .isEqualTo(NivelPrecipitacion.MEDIA);

        lectura.setLluvia7dMm(new BigDecimal("0.01"));

        assertThat(clasificador.clasificar(
                lectura, minima))
                .isEqualTo(NivelPrecipitacion.ALTA);
    }

    private void verificarNoDisponible(
            LecturaClimatica lectura
    ) {
        assertThat(clasificador.clasificar(
                lectura, configuracion))
                .isEqualTo(NivelPrecipitacion.NO_DISPONIBLE);
    }

    private void verificarConfiguracionInvalida(
            ConfiguracionClimaticaDto configuracionInvalida,
            String mensaje
    ) {
        var lectura = crearLectura(
                "20.00",
                OrigenClimatico.OPEN_METEO
        );

        assertThatThrownBy(() -> clasificador.clasificar(
                lectura, configuracionInvalida))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining(mensaje);
    }

    private static ConfiguracionClimaticaDto crearConfiguracion(
            String bajo,
            String alto
    ) {
        return new ConfiguracionClimaticaDto(
                1,
                bajo == null ? null : new BigDecimal(bajo),
                alto == null ? null : new BigDecimal(alto),
                2,
                24
        );
    }

    private LecturaClimatica crearLectura(
            String lluvia,
            OrigenClimatico origen
    ) {
        var lectura = new LecturaClimatica();

        lectura.setLluvia7dMm(
                lluvia == null ? null : new BigDecimal(lluvia)
        );

        lectura.setOrigen(origen);

        lectura.setEstimada(
                origen != null
                && origen != OrigenClimatico.OPEN_METEO
        );

        return lectura;
    }
}