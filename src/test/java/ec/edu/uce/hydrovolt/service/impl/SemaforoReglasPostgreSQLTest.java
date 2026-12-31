package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.embalse.ReglaSemaforoRequest;
import ec.edu.uce.hydrovolt.model.ReglaSemaforo;
import ec.edu.uce.hydrovolt.model.enums.ColorSemaforo;
import ec.edu.uce.hydrovolt.repository.ReglaSemaforoRepository;
import ec.edu.uce.hydrovolt.service.SemaforoService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.driver-class-name=org.postgresql.Driver",
        "spring.datasource.url=${HYDROVOLT_MANUAL_DB_URL}",
        "spring.datasource.username=${HYDROVOLT_MANUAL_DB_USER}",
        "spring.datasource.password=${HYDROVOLT_MANUAL_DB_PASSWORD}",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.flyway.enabled=true"
})
@EnabledIfSystemProperty(
        named = "hydrovolt.prueba.reglas",
        matches = "true")
@Transactional
class SemaforoReglasPostgreSQLTest {

    @Autowired
    private SemaforoService servicio;

    @Autowired
    private ReglaSemaforoRepository repositorio;

    @Test
    void debeActualizarReglasYRevertirTransaccion() {

        ReglaSemaforo verde = repositorio
                .findByColor(ColorSemaforo.VERDE)
                .orElseThrow();

        ReglaSemaforo amarillo = repositorio
                .findByColor(ColorSemaforo.AMARILLO)
                .orElseThrow();

        BigDecimal verdeOriginal = verde.getDiasMin();
        BigDecimal amarilloOriginal = amarillo.getDiasMax();

        assertEquals(new BigDecimal("25.01"), verdeOriginal);
        assertEquals(new BigDecimal("25.00"), amarilloOriginal);

        System.out.println("===== REGLAS ORIGINALES =====");
        System.out.println("Verde minimo: " + verdeOriginal);
        System.out.println("Amarillo maximo: " + amarilloOriginal);

        ReglaSemaforoRequest solicitud = new ReglaSemaforoRequest(
                ColorSemaforo.VERDE,
                new BigDecimal("30.00"),
                null,
                0,
                0);

        servicio.actualizarRegla(verde.getId(), solicitud);

        repositorio.flush();

        ReglaSemaforo verdeActualizado = repositorio
                .findByColor(ColorSemaforo.VERDE)
                .orElseThrow();

        ReglaSemaforo amarilloActualizado = repositorio
                .findByColor(ColorSemaforo.AMARILLO)
                .orElseThrow();

        assertEquals(new BigDecimal("30.00"),
                verdeActualizado.getDiasMin());

        assertEquals(new BigDecimal("29.99"),
                amarilloActualizado.getDiasMax());

        System.out.println("===== REGLAS ACTUALIZADAS =====");
        System.out.println("Verde minimo: "
                + verdeActualizado.getDiasMin());
        System.out.println("Amarillo maximo: "
                + amarilloActualizado.getDiasMax());

        assertEquals(ColorSemaforo.AMARILLO,
                servicio.clasificarPorDiasReserva(
                        new BigDecimal("29.99")).getColor());

        assertEquals(ColorSemaforo.VERDE,
                servicio.clasificarPorDiasReserva(
                        new BigDecimal("30.00")).getColor());

        System.out.println("===== CLASIFICACION CORRECTA =====");
        System.out.println("29.99 dias: AMARILLO");
        System.out.println("30.00 dias: VERDE");

        TestTransaction.flagForRollback();
        TestTransaction.end();

        TestTransaction.start();

        assertEquals(verdeOriginal,
                repositorio.findByColor(ColorSemaforo.VERDE)
                        .orElseThrow().getDiasMin());

        assertEquals(amarilloOriginal,
                repositorio.findByColor(ColorSemaforo.AMARILLO)
                        .orElseThrow().getDiasMax());

        assertEquals(4L, repositorio.count());

        System.out.println("===== ROLLBACK CORRECTO =====");
        System.out.println("Reglas originales conservadas.");

        TestTransaction.flagForRollback();
    }
}