package ec.edu.uce.hydrovolt.service;

import ec.edu.uce.hydrovolt.dto.simulacion.AutonomiaDiagnosticoDto;
import ec.edu.uce.hydrovolt.model.Generador;
import ec.edu.uce.hydrovolt.model.Planta;
import ec.edu.uce.hydrovolt.model.Ups;
import ec.edu.uce.hydrovolt.service.impl.AutonomiaServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AutonomiaServiceImplTest {

    private AutonomiaServiceImpl autonomiaService;
    private Planta planta;

    @BeforeEach
    void setUp() {
        autonomiaService = new AutonomiaServiceImpl();

        Generador generador = new Generador();
        generador.setId(1);
        generador.setMarca("Caterpillar");
        generador.setModelo("C9-250kW");
        generador.setPotenciaKw(new BigDecimal("250.00"));
        generador.setConsumoGalKwh50(new BigDecimal("0.0780"));
        generador.setConsumoGalKwh75(new BigDecimal("0.0720"));
        generador.setConsumoGalKwh100(new BigDecimal("0.0700"));

        Ups ups = new Ups();
        ups.setId(1);
        ups.setMarca("APC");
        ups.setModelo("Symmetra PX");
        ups.setCapacidadWh(new BigDecimal("15000.00"));
        ups.setEficiencia(new BigDecimal("0.90"));

        planta = new Planta();
        planta.setId(1);
        planta.setNombre("Planta Agroindustrial Lácteos del Pichincha S.A.");
        planta.setRuc("1799999999001");
        planta.setCapacidadTanqueGal(new BigDecimal("500.00"));
        planta.setDieselActualGal(new BigDecimal("120.00"));
        planta.setGenerador(generador);
        planta.setUps(ups);
    }

    @Test
    @DisplayName("Apéndice A Escenario 1: 180 kW (72% carga) produce 9.17 horas de autonomía")
    void diagnosticarEscenario180Kw() {
        AutonomiaDiagnosticoDto resultado = autonomiaService.diagnosticar(planta, new BigDecimal("180"));

        assertEquals(new BigDecimal("72.00"), resultado.porcentajeCarga());
        assertEquals(new BigDecimal("0.0727"), resultado.consumoEspecificoGalKwh());
        assertEquals(new BigDecimal("13.09"), resultado.consumoGalHora());
        assertEquals(new BigDecimal("9.17"), resultado.autonomiaDieselHoras());
        assertFalse(resultado.sobrecarga());
        assertTrue(resultado.alcanzaCorte());
    }

    @Test
    @DisplayName("Apéndice A Escenario 2: 160 kW (64% carga) produce 10.05 horas de autonomía")
    void diagnosticarEscenario160Kw() {
        AutonomiaDiagnosticoDto resultado = autonomiaService.diagnosticar(planta, new BigDecimal("160"));

        assertEquals(new BigDecimal("64.00"), resultado.porcentajeCarga());
        assertEquals(new BigDecimal("0.0746"), resultado.consumoEspecificoGalKwh());
        assertEquals(new BigDecimal("11.94"), resultado.consumoGalHora());
        assertEquals(new BigDecimal("10.05"), resultado.autonomiaDieselHoras());
        assertFalse(resultado.sobrecarga());
        assertTrue(resultado.alcanzaCorte());
    }

    @Test
    @DisplayName("Apéndice A Escenario 3: 120 kW (48% carga, clamp a 50%) produce 12.82 horas de autonomía")
    void diagnosticarEscenario120KwClamp50() {
        AutonomiaDiagnosticoDto resultado = autonomiaService.diagnosticar(planta, new BigDecimal("120"));

        assertEquals(new BigDecimal("48.00"), resultado.porcentajeCarga());
        assertEquals(new BigDecimal("0.0780"), resultado.consumoEspecificoGalKwh());
        assertEquals(new BigDecimal("9.36"), resultado.consumoGalHora());
        assertEquals(new BigDecimal("12.82"), resultado.autonomiaDieselHoras());
        assertFalse(resultado.sobrecarga());
        assertTrue(resultado.alcanzaCorte());
    }

    @Test
    @DisplayName("Interpolación en tramo 75%-100% y clamp superior en >= 100%")
    void interpolarTramoSuperiorYClamp100() {
        BigDecimal consumo90 = autonomiaService.calcularConsumoEspecificoInterpolado(planta, new BigDecimal("90"));
        BigDecimal consumo110 = autonomiaService.calcularConsumoEspecificoInterpolado(planta, new BigDecimal("110"));

        assertEquals(new BigDecimal("0.0708"), consumo90);
        assertEquals(new BigDecimal("0.0700"), consumo110);
    }

    @Test
    @DisplayName("Tanque vacío (0 galones) retorna 0.00 horas y alerta de corte insuficiente")
    void diagnosticarTanqueVacio() {
        planta.setDieselActualGal(BigDecimal.ZERO);

        AutonomiaDiagnosticoDto resultado = autonomiaService.diagnosticar(planta, new BigDecimal("180"));

        assertEquals(new BigDecimal("0.00"), resultado.autonomiaDieselHoras());
        assertFalse(resultado.alcanzaCorte());
        assertFalse(resultado.sobrecarga());
    }

    @Test
    @DisplayName("Consumo mayor a potencia del generador activa advertencia de sobrecarga")
    void diagnosticarSobrecarga() {
        AutonomiaDiagnosticoDto resultado = autonomiaService.diagnosticar(planta, new BigDecimal("260"));

        assertEquals(new BigDecimal("104.00"), resultado.porcentajeCarga());
        assertEquals(new BigDecimal("0.0700"), resultado.consumoEspecificoGalKwh());
        assertTrue(resultado.sobrecarga());
    }

    @Test
    @DisplayName("Cálculo de minutos de respaldo UPS según fórmula (capacidadWh * eficiencia / consumoW) * 60")
    void calcularMinutosUps() {
        BigDecimal minutos = autonomiaService.calcularMinutosUps(planta, new BigDecimal("180"));
        assertEquals(new BigDecimal("4.50"), minutos);

        planta.setUps(null);
        BigDecimal sinUps = autonomiaService.calcularMinutosUps(planta, new BigDecimal("180"));
        assertEquals(new BigDecimal("0.00"), sinUps);
    }

    @Test
    @DisplayName("Validación de rango de horas de corte entre 1 y 24")
    void validarHorasCorteFueraDeRango() {
        BigDecimal consumo = new BigDecimal("180");

        assertThrows(IllegalArgumentException.class, () -> autonomiaService.diagnosticar(planta, consumo, 0));
        assertThrows(IllegalArgumentException.class, () -> autonomiaService.diagnosticar(planta, consumo, 25));

        AutonomiaDiagnosticoDto corteLargo = autonomiaService.diagnosticar(planta, consumo, 12);
        assertFalse(corteLargo.alcanzaCorte());
    }

    @Test
    @DisplayName("Validación de entradas nulas, negativas y consumo cero")
    void validarEntradasInvalidasYConsumoCero() {
        BigDecimal consumo = new BigDecimal("100");
        assertThrows(IllegalArgumentException.class, () -> autonomiaService.diagnosticar(null, consumo));
        assertThrows(IllegalArgumentException.class, () -> autonomiaService.diagnosticar(planta, null));
        assertThrows(IllegalArgumentException.class, () -> autonomiaService.diagnosticar(planta, new BigDecimal("-1")));

        assertThrows(IllegalArgumentException.class, () -> autonomiaService.calcularConsumoEspecificoInterpolado(null, new BigDecimal("50")));
        assertThrows(IllegalArgumentException.class, () -> autonomiaService.calcularConsumoEspecificoInterpolado(planta, null));

        AutonomiaDiagnosticoDto consumoCero = autonomiaService.diagnosticar(planta, BigDecimal.ZERO);
        assertEquals(new BigDecimal("0.00"), consumoCero.autonomiaDieselHoras());
        assertEquals(new BigDecimal("0.00"), consumoCero.autonomiaUpsMinutos());

        planta.getGenerador().setPotenciaKw(BigDecimal.ZERO);
        assertThrows(IllegalArgumentException.class, () -> autonomiaService.diagnosticar(planta, consumo));

        planta.setGenerador(null);
        assertThrows(IllegalArgumentException.class, () -> autonomiaService.diagnosticar(planta, consumo));
        assertThrows(IllegalArgumentException.class, () -> autonomiaService.calcularConsumoEspecificoInterpolado(planta, new BigDecimal("60")));
    }
}