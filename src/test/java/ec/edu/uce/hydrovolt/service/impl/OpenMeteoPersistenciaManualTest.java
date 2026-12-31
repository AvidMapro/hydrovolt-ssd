package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.embalse.PronosticoLluviaDto;
import ec.edu.uce.hydrovolt.model.LecturaClimatica;
import ec.edu.uce.hydrovolt.model.enums.OrigenClimatico;
import ec.edu.uce.hydrovolt.repository.LecturaClimaticaRepository;
import ec.edu.uce.hydrovolt.service.OpenMeteoClient;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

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
        named = "hydrovolt.prueba.persistencia",
        matches = "true"
)
class OpenMeteoPersistenciaManualTest {

    @Autowired
    private OpenMeteoClient cliente;

    @Autowired
    private LecturaClimaticaRepository repositorio;

    @Test
    void debeGuardarPronosticosRealesEnPostgreSQL() {

        comprobarPersistencia(1, "Mazar");
        comprobarPersistencia(2, "Amaluza");
    }

    private void comprobarPersistencia(
            Integer embalseId,
            String nombre) {

        Long idAnterior = repositorio
                .findTopByEmbalseIdOrderByFechaHoraDescIdDesc(
                        embalseId)
                .map(LecturaClimatica::getId)
                .orElse(0L);

        PronosticoLluviaDto resultado =
                cliente.consultarPronostico7Dias(embalseId);

        LecturaClimatica guardada = repositorio
                .findTopByEmbalseIdOrderByFechaHoraDescIdDesc(
                        embalseId)
                .orElseThrow();

        assertTrue(guardada.getId() > idAnterior);

        assertEquals(
                resultado.lluvia7dMm(),
                guardada.getLluvia7dMm()
        );

        assertFalse(resultado.estimada());
        assertFalse(guardada.isEstimada());
        assertNotNull(guardada.getFechaHora());

        assertEquals(
                OrigenClimatico.OPEN_METEO,
                guardada.getOrigen()
        );

        System.out.println(
                "\n===== PRONOSTICO ALMACENADO ====="
        );

        System.out.println("Embalse: " + nombre);
        System.out.println("ID registro: " + guardada.getId());
        System.out.println("Fecha: " + guardada.getFechaHora());
        System.out.println("Lluvia 7 dias: "
                + guardada.getLluvia7dMm() + " mm");
        System.out.println("Estimada: " + guardada.isEstimada());
        System.out.println("Origen: " + guardada.getOrigen());

        System.out.println(
                "================================="
        );
    }
}
