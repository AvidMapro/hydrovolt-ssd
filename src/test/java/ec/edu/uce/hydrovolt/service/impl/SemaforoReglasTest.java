package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.embalse.ReglaSemaforoRequest;
import ec.edu.uce.hydrovolt.exception.BusinessValidationException;
import ec.edu.uce.hydrovolt.model.ReglaSemaforo;
import ec.edu.uce.hydrovolt.model.enums.ColorSemaforo;
import ec.edu.uce.hydrovolt.repository.ReglaSemaforoRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SemaforoReglasTest {

    @Mock
    private ReglaSemaforoRepository repositorio;

    @InjectMocks
    private SemaforoServiceImpl servicio;

    private List<ReglaSemaforo> reglas;

    @BeforeEach
    void prepararReglas() {

        reglas = List.of(
                crear(1, ColorSemaforo.VERDE, "25.01", null, 0, 0),
                crear(2, ColorSemaforo.AMARILLO, "15.00", "25.00", 3, 4),
                crear(3, ColorSemaforo.NARANJA, "8.00", "14.99", 6, 8),
                crear(4, ColorSemaforo.ROJO, "0.00", "7.99", 10, 14));
    }

    @Test
    void debeListarReglas() {

        when(repositorio.findAllByOrderByDiasMinDesc())
                .thenReturn(reglas);

        assertEquals(reglas, servicio.listarReglas());

        verify(repositorio).findAllByOrderByDiasMinDesc();
    }

    @Test
    void debeActualizarVerdeYAjustarAmarillo() {

        prepararActualizacion();

        ReglaSemaforo resultado = servicio.actualizarRegla(
                1, solicitud(ColorSemaforo.VERDE, "30.00", null, 0, 0));

        assertEquals(new BigDecimal("30.00"), resultado.getDiasMin());
        assertEquals(new BigDecimal("29.99"), reglas.get(1).getDiasMax());

        verify(repositorio).saveAll(reglas);
    }

    @Test
    void debeActualizarAmarilloYAjustarVecinas() {

        prepararActualizacion();

        servicio.actualizarRegla(
                2, solicitud(ColorSemaforo.AMARILLO, "16.00", "28.00", 3, 5));

        assertEquals(new BigDecimal("28.01"), reglas.get(0).getDiasMin());
        assertEquals(new BigDecimal("15.99"), reglas.get(2).getDiasMax());

        verify(repositorio).saveAll(reglas);
    }

    @Test
    void debeActualizarNaranjaYAjustarVecinas() {

        prepararActualizacion();

        servicio.actualizarRegla(
                3, solicitud(ColorSemaforo.NARANJA, "9.00", "16.00", 6, 9));

        assertEquals(new BigDecimal("16.01"), reglas.get(1).getDiasMin());
        assertEquals(new BigDecimal("8.99"), reglas.get(3).getDiasMax());

        verify(repositorio).saveAll(reglas);
    }

    @Test
    void debeActualizarRojoYAjustarNaranja() {

        prepararActualizacion();

        servicio.actualizarRegla(
                4, solicitud(ColorSemaforo.ROJO, "0.00", "9.99", 10, 15));

        assertEquals(new BigDecimal("10.00"), reglas.get(2).getDiasMin());

        verify(repositorio).saveAll(reglas);
    }

    @Test
    void debeRechazarReglaInexistente() {

        prepararActualizacion();

        assertThrows(BusinessValidationException.class,
                () -> servicio.actualizarRegla(
                        99, solicitud(ColorSemaforo.VERDE, "30.00", null, 0, 0)));

        verify(repositorio, never()).saveAll(anyList());
    }

    @Test
    void debeRechazarCambioDeColor() {

        prepararActualizacion();

        assertThrows(BusinessValidationException.class,
                () -> servicio.actualizarRegla(
                        1, solicitud(ColorSemaforo.ROJO, "0.00", "7.99", 10, 14)));

        verify(repositorio, never()).saveAll(anyList());
    }

    @Test
    void debeRechazarSolicitudNula() {

        assertThrows(BusinessValidationException.class,
                () -> servicio.actualizarRegla(1, null));

        verifyNoInteractions(repositorio);
    }

    @Test
    void debeRechazarDiasNegativos() {

        rechazar(4, solicitud(ColorSemaforo.ROJO, "-1.00", "7.99", 10, 14));
    }

    @Test
    void debeRechazarRangoInvertido() {

        rechazar(2, solicitud(ColorSemaforo.AMARILLO, "20.00", "15.00", 3, 4));
    }

    @Test
    void debeRechazarHorasSuperioresA24() {

        rechazar(4, solicitud(ColorSemaforo.ROJO, "0.00", "7.99", 10, 25));
    }

    @Test
    void debeRechazarHorasNegativas() {

        rechazar(1, solicitud(ColorSemaforo.VERDE, "25.01", null, -1, 0));
    }

    @Test
    void debeRechazarHorasInvertidas() {

        rechazar(2, solicitud(ColorSemaforo.AMARILLO, "15.00", "25.00", 8, 3));
    }

    @Test
    void debeRechazarRojoQueNoComienzaEnCero() {

        rechazar(4, solicitud(ColorSemaforo.ROJO, "1.00", "7.99", 10, 14));
    }

    @Test
    void debeRechazarVerdeConMaximoLimitado() {

        rechazar(1, solicitud(ColorSemaforo.VERDE, "25.01", "40.00", 0, 0));
    }

    @Test
    void debeRechazarAmarilloSinMaximo() {

        rechazar(2, solicitud(ColorSemaforo.AMARILLO, "15.00", null, 3, 4));
    }

    @Test
    void debeRechazarPrecisionExcesiva() {

        rechazar(1, solicitud(ColorSemaforo.VERDE, "25.123", null, 0, 0));
    }

    @Test
    void debeRechazarDiasFueraDelLimite() {

        rechazar(1, solicitud(ColorSemaforo.VERDE, "1000.00", null, 0, 0));
    }

    @Test
    void debeRechazarCambioQueInvalidaReglaVecina() {

        prepararActualizacion();

        assertThrows(BusinessValidationException.class,
                () -> servicio.actualizarRegla(
                        1, solicitud(ColorSemaforo.VERDE, "10.00", null, 0, 0)));

        verify(repositorio, never()).saveAll(anyList());
    }

    @Test
    void debeRechazarConfiguracionIncompleta() {

        when(repositorio.buscarReglasParaActualizar())
                .thenReturn(List.of(reglas.get(0)));

        assertThrows(BusinessValidationException.class,
                () -> servicio.actualizarRegla(
                        1, solicitud(ColorSemaforo.VERDE, "30.00", null, 0, 0)));

        verify(repositorio, never()).saveAll(anyList());
    }

    private void prepararActualizacion() {

        when(repositorio.buscarReglasParaActualizar())
                .thenReturn(reglas);
    }

    private void rechazar(Integer id, ReglaSemaforoRequest request) {

        assertThrows(BusinessValidationException.class,
                () -> servicio.actualizarRegla(id, request));

        verifyNoInteractions(repositorio);
    }

    private ReglaSemaforoRequest solicitud(
            ColorSemaforo color,
            String minimo,
            String maximo,
            int horasMin,
            int horasMax) {

        return new ReglaSemaforoRequest(
                color,
                new BigDecimal(minimo),
                maximo == null ? null : new BigDecimal(maximo),
                horasMin,
                horasMax);
    }

    private ReglaSemaforo crear(
            Integer id,
            ColorSemaforo color,
            String minimo,
            String maximo,
            int horasMin,
            int horasMax) {

        ReglaSemaforo regla = new ReglaSemaforo();

        regla.setId(id);
        regla.setColor(color);
        regla.setDiasMin(new BigDecimal(minimo));
        regla.setDiasMax(maximo == null ? null : new BigDecimal(maximo));
        regla.setHorasCorteMin(horasMin);
        regla.setHorasCorteMax(horasMax);

        return regla;
    }
}