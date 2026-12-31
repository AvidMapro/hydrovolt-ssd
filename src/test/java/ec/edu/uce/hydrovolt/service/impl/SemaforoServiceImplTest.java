package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.exception.BusinessValidationException;
import ec.edu.uce.hydrovolt.model.ReglaSemaforo;
import ec.edu.uce.hydrovolt.model.enums.ColorSemaforo;
import ec.edu.uce.hydrovolt.repository.ReglaSemaforoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SemaforoServiceImplTest {

    @Mock
    private ReglaSemaforoRepository reglaSemaforoRepository;

    @Mock
    private ec.edu.uce.hydrovolt.repository.EmbalseRepository embalseRepository;

    @Mock
    private ec.edu.uce.hydrovolt.repository.LecturaEmbalseRepository lecturaEmbalseRepository;

    @Mock
    private ec.edu.uce.hydrovolt.repository.LecturaClimaticaRepository lecturaClimaticaRepository;

    @Mock
    private ec.edu.uce.hydrovolt.service.ConfiguracionClimaticaService configuracionClimaticaService;

    @Mock
    private MotorSemaforo motorSemaforo;

    @InjectMocks
    private SemaforoServiceImpl service;

    @ParameterizedTest
    @CsvSource({
            "0.00, ROJO",
            "7.99, ROJO",
            "8.00, NARANJA",
            "14.21, NARANJA",
            "14.99, NARANJA",
            "15.00, AMARILLO",
            "25.00, AMARILLO",
            "25.01, VERDE",
            "40.00, VERDE",
            "999.00, VERDE"
    })
    void debeClasificarSegunDiasReserva(
            String dias, ColorSemaforo colorEsperado) {

        prepararReglas();

        ReglaSemaforo resultado =
                service.clasificarPorDiasReserva(
                        new BigDecimal(dias));

        assertEquals(colorEsperado, resultado.getColor());
    }

    @Test
    void debeRechazarDiasNegativos() {
        BigDecimal diasNegativos = new BigDecimal("-1");

        assertThrows(BusinessValidationException.class,
                () -> service.clasificarPorDiasReserva(diasNegativos));

        verifyNoInteractions(reglaSemaforoRepository);
    }

    @Test
    void debeRechazarDiasNulos() {
        assertThrows(BusinessValidationException.class,
                () -> service.clasificarPorDiasReserva(null));

        verifyNoInteractions(reglaSemaforoRepository);
    }

    @Test
    void debeRechazarAusenciaDeReglas() {
        BigDecimal dias = new BigDecimal("10");

        when(reglaSemaforoRepository
                .findAllByOrderByDiasMinDesc())
                .thenReturn(List.of());

        assertThrows(BusinessValidationException.class,
                () -> service.clasificarPorDiasReserva(dias));
    }

    @Test
    void debeRechazarRangoSinReglaConfigurada() {
        BigDecimal dias = new BigDecimal("10");

        when(reglaSemaforoRepository
                .findAllByOrderByDiasMinDesc())
                .thenReturn(List.of(
                        crearRegla(1, ColorSemaforo.VERDE,
                                "25.01", null, 0, 0),
                        crearRegla(4, ColorSemaforo.ROJO,
                                "0.00", "7.99", 10, 14)));

        assertThrows(BusinessValidationException.class,
                () -> service.clasificarPorDiasReserva(dias));
    }

    private void prepararReglas() {
        when(reglaSemaforoRepository
                .findAllByOrderByDiasMinDesc())
                .thenReturn(List.of(
                        crearRegla(1, ColorSemaforo.VERDE,
                                "25.01", null, 0, 0),
                        crearRegla(2, ColorSemaforo.AMARILLO,
                                "15.00", "25.00", 3, 4),
                        crearRegla(3, ColorSemaforo.NARANJA,
                                "8.00", "14.99", 6, 8),
                        crearRegla(4, ColorSemaforo.ROJO,
                                "0.00", "7.99", 10, 14)));
    }

    private ReglaSemaforo crearRegla(
            Integer id, ColorSemaforo color,
            String minimo, String maximo,
            int horasMin, int horasMax) {

        ReglaSemaforo regla = new ReglaSemaforo();
        regla.setId(id);
        regla.setColor(color);
        regla.setDiasMin(new BigDecimal(minimo));
        regla.setDiasMax(maximo == null
                ? null : new BigDecimal(maximo));
        regla.setHorasCorteMin(horasMin);
        regla.setHorasCorteMax(horasMax);

        return regla;
    }
}
