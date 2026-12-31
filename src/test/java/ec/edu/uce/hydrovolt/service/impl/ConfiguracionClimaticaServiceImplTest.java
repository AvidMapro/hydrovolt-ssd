package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.embalse.ConfiguracionClimaticaDto;
import ec.edu.uce.hydrovolt.dto.embalse.ConfiguracionClimaticaRequest;
import ec.edu.uce.hydrovolt.exception.BusinessValidationException;
import ec.edu.uce.hydrovolt.model.ConfiguracionClimaticaSemaforo;
import ec.edu.uce.hydrovolt.repository.ConfiguracionClimaticaSemaforoRepository;

import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ConfiguracionClimaticaServiceImplTest {

    private static ValidatorFactory factory;

    @Mock
    private ConfiguracionClimaticaSemaforoRepository repositorio;

    private ConfiguracionClimaticaServiceImpl servicio;

    @BeforeAll
    static void inicializarValidador() {
        factory = Validation.buildDefaultValidatorFactory();
    }

    @AfterAll
    static void cerrarValidador() {
        factory.close();
    }

    @BeforeEach
    void prepararServicio() {

        servicio = new ConfiguracionClimaticaServiceImpl(
                repositorio,
                factory.getValidator()
        );
    }

    @Test
    @DisplayName("CP-SCC01: Consultar configuracion existente")
    void debeConsultarConfiguracion() {

        when(repositorio.findById(1))
                .thenReturn(Optional.of(crearConfiguracion()));

        ConfiguracionClimaticaDto resultado =
                servicio.obtenerConfiguracion();

        assertThat(resultado.id()).isEqualTo(1);

        assertThat(resultado.lluviaBajaUmbralMm())
                .isEqualByComparingTo("10.00");

        assertThat(resultado.lluviaAltaUmbralMm())
                .isEqualByComparingTo("30.00");

        assertThat(resultado.vigenciaHidraulicaDias())
                .isEqualTo(2);

        assertThat(resultado.vigenciaClimaticaHoras())
                .isEqualTo(24);

        verify(repositorio).findById(1);
        verifyNoMoreInteractions(repositorio);
    }

    @Test
    @DisplayName("CP-SCC02: Consultar configuracion inexistente")
    void debeRechazarConsultaInexistente() {

        when(repositorio.findById(1))
                .thenReturn(Optional.empty());

        assertThatThrownBy(servicio::obtenerConfiguracion)
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("No existe");

        verify(repositorio).findById(1);
        verifyNoMoreInteractions(repositorio);
    }

    @Test
    @DisplayName("CP-SCC03: Actualizar parametros validos")
    void debeActualizarConfiguracion() {

        var configuracion = crearConfiguracion();

        when(repositorio.findById(1))
                .thenReturn(Optional.of(configuracion));

        when(repositorio.save(configuracion))
                .thenReturn(configuracion);

        var request = crearRequest("15.00", "40.00", 3, 48);

        var resultado = servicio.actualizarConfiguracion(request);

        assertThat(resultado.id()).isEqualTo(1);

        assertThat(resultado.lluviaBajaUmbralMm())
                .isEqualByComparingTo("15.00");

        assertThat(resultado.lluviaAltaUmbralMm())
                .isEqualByComparingTo("40.00");

        assertThat(resultado.vigenciaHidraulicaDias())
                .isEqualTo(3);

        assertThat(resultado.vigenciaClimaticaHoras())
                .isEqualTo(48);

        assertThat(configuracion.getId()).isEqualTo(1);

        assertThat(configuracion.getLluviaBajaUmbralMm())
                .isEqualByComparingTo("15.00");

        assertThat(configuracion.getLluviaAltaUmbralMm())
                .isEqualByComparingTo("40.00");

        assertThat(configuracion.getVigenciaHidraulicaDias())
                .isEqualTo(3);

        assertThat(configuracion.getVigenciaClimaticaHoras())
                .isEqualTo(48);

        verify(repositorio).findById(1);
        verify(repositorio).save(configuracion);
        verifyNoMoreInteractions(repositorio);
    }

    @Test
    @DisplayName("CP-SCC04: Actualizar configuracion inexistente")
    void debeRechazarActualizacionInexistente() {

        when(repositorio.findById(1))
                .thenReturn(Optional.empty());

        var request = crearRequest("15.00", "40.00", 3, 48);

        assertThatThrownBy(
                () -> servicio.actualizarConfiguracion(request))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("No existe");

        verify(repositorio).findById(1);
        verify(repositorio, never()).save(any());
    }

    @Test
    @DisplayName("CP-SCC05: Rechazar solicitud nula")
    void debeRechazarSolicitudNula() {

        verificarSolicitudInvalida(null, "obligatoria");
    }

    @Test
    @DisplayName("CP-SCC06: Rechazar parametros nulos")
    void debeRechazarParametrosNulos() {

        var request = new ConfiguracionClimaticaRequest(
                null, null, null, null
        );

        assertThatThrownBy(
                () -> servicio.actualizarConfiguracion(request))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("lluvia baja es obligatorio")
                .hasMessageContaining("lluvia alta es obligatorio")
                .hasMessageContaining("vigencia hidraulica es obligatoria")
                .hasMessageContaining("vigencia climatica es obligatoria");

        verifyNoInteractions(repositorio);
    }

    @Test
    @DisplayName("CP-SCC07: Rechazar umbral bajo negativo")
    void debeRechazarUmbralNegativo() {

        verificarSolicitudInvalida(
                crearRequest("-1.00", "30.00", 2, 24),
                "no puede ser negativo"
        );
    }

    @Test
    @DisplayName("CP-SCC08: Rechazar umbrales iguales")
    void debeRechazarUmbralesIguales() {

        verificarSolicitudInvalida(
                crearRequest("20.00", "20.0", 2, 24),
                "debe ser mayor que el umbral de lluvia baja"
        );
    }

    @Test
    @DisplayName("CP-SCC09: Rechazar umbral alto menor")
    void debeRechazarUmbralAltoMenor() {

        verificarSolicitudInvalida(
                crearRequest("40.00", "20.00", 2, 24),
                "debe ser mayor que el umbral de lluvia baja"
        );
    }

    @Test
    @DisplayName("CP-SCC10: Rechazar vigencia hidraulica cero")
    void debeRechazarVigenciaHidraulicaCero() {

        verificarSolicitudInvalida(
                crearRequest("10.00", "30.00", 0, 24),
                "al menos un dia"
        );
    }

    @Test
    @DisplayName("CP-SCC11: Rechazar vigencia climatica negativa")
    void debeRechazarVigenciaClimaticaNegativa() {

        verificarSolicitudInvalida(
                crearRequest("10.00", "30.00", 2, -1),
                "al menos una hora"
        );
    }

    @Test
    @DisplayName("CP-SCC12: Rechazar exceso de precision")
    void debeRechazarExcesoPrecision() {

        verificarSolicitudInvalida(
                crearRequest("10.123", "30.123", 2, 24),
                "cinco enteros y dos decimales"
        );
    }

    @Test
    @DisplayName("CP-SCC13: Aceptar valores minimos")
    void debeAceptarValoresMinimos() {

        var configuracion = crearConfiguracion();

        when(repositorio.findById(1))
                .thenReturn(Optional.of(configuracion));

        when(repositorio.save(configuracion))
                .thenReturn(configuracion);

        var resultado = servicio.actualizarConfiguracion(
                crearRequest("0.00", "0.01", 1, 1)
        );

        assertThat(resultado.id()).isEqualTo(1);

        assertThat(resultado.lluviaBajaUmbralMm())
                .isEqualByComparingTo("0.00");

        assertThat(resultado.lluviaAltaUmbralMm())
                .isEqualByComparingTo("0.01");

        assertThat(resultado.vigenciaHidraulicaDias())
                .isEqualTo(1);

        assertThat(resultado.vigenciaClimaticaHoras())
                .isEqualTo(1);

        verify(repositorio).save(configuracion);
    }

    @Test
    @DisplayName("CP-SCC14: Propagar error de persistencia")
    void debePropagarErrorPersistencia() {

        var configuracion = crearConfiguracion();

        when(repositorio.findById(1))
                .thenReturn(Optional.of(configuracion));

        when(repositorio.save(configuracion))
                .thenThrow(new DataIntegrityViolationException(
                        "Error de persistencia"));

        var request = crearRequest("15.00", "40.00", 3, 48);

        assertThatThrownBy(
                () -> servicio.actualizarConfiguracion(request))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("Error de persistencia");

        verify(repositorio).save(configuracion);
    }

    private void verificarSolicitudInvalida(
            ConfiguracionClimaticaRequest request,
            String mensaje
    ) {
        assertThatThrownBy(
                () -> servicio.actualizarConfiguracion(request))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining(mensaje);

        verifyNoInteractions(repositorio);
    }

    private ConfiguracionClimaticaSemaforo crearConfiguracion() {

        var configuracion = new ConfiguracionClimaticaSemaforo();

        configuracion.setId(1);
        configuracion.setLluviaBajaUmbralMm(new BigDecimal("10.00"));
        configuracion.setLluviaAltaUmbralMm(new BigDecimal("30.00"));
        configuracion.setVigenciaHidraulicaDias(2);
        configuracion.setVigenciaClimaticaHoras(24);

        return configuracion;
    }

    private ConfiguracionClimaticaRequest crearRequest(
            String lluviaBaja,
            String lluviaAlta,
            Integer dias,
            Integer horas
    ) {
        return new ConfiguracionClimaticaRequest(
                new BigDecimal(lluviaBaja),
                new BigDecimal(lluviaAlta),
                dias,
                horas
        );
    }
}