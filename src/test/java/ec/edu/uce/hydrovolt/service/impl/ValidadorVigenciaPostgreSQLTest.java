package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.embalse.ConfiguracionClimaticaDto;
import ec.edu.uce.hydrovolt.model.Embalse;
import ec.edu.uce.hydrovolt.model.LecturaClimatica;
import ec.edu.uce.hydrovolt.model.LecturaEmbalse;
import ec.edu.uce.hydrovolt.model.enums.EstadoVigencia;
import ec.edu.uce.hydrovolt.model.enums.OrigenClimatico;
import ec.edu.uce.hydrovolt.repository.EmbalseRepository;
import ec.edu.uce.hydrovolt.repository.LecturaClimaticaRepository;
import ec.edu.uce.hydrovolt.repository.LecturaEmbalseRepository;
import ec.edu.uce.hydrovolt.service.ConfiguracionClimaticaService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
    "spring.datasource.driver-class-name=org.postgresql.Driver",
    "spring.datasource.url=${HYDROVOLT_MANUAL_DB_URL}",
    "spring.datasource.username=${HYDROVOLT_MANUAL_DB_USER}",
    "spring.datasource.password=${HYDROVOLT_MANUAL_DB_PASSWORD}",
    "spring.jpa.hibernate.ddl-auto=validate",
    "spring.flyway.enabled=false"
})
@EnabledIfSystemProperty(
    named = "hydrovolt.prueba.vigencia",
    matches = "true"
)
@Transactional(readOnly = true)
class ValidadorVigenciaPostgreSQLTest {

    @Autowired
    private ValidadorVigencia validador;

    @Autowired
    private ConfiguracionClimaticaService configuracionService;

    @Autowired
    private EmbalseRepository embalseRepository;

    @Autowired
    private LecturaEmbalseRepository hidraulicaRepository;

    @Autowired
    private LecturaClimaticaRepository climaticaRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void debeValidarInformacionAlmacenadaEnPostgreSQL() {

        jdbc.execute("SET TRANSACTION READ ONLY");

        LocalDateTime referencia = jdbc.queryForObject(
            """
            SELECT CURRENT_TIMESTAMP AT TIME ZONE
                'America/Guayaquil'
            """,
            LocalDateTime.class
        );

        assertNotNull(referencia);

        long totalHidraulicas = hidraulicaRepository.count();
        long totalClimaticas = climaticaRepository.count();

        ConfiguracionClimaticaDto config =
                configuracionService.obtenerConfiguracion();

        assertNotNull(config);
        assertTrue(config.vigenciaHidraulicaDias() > 0);
        assertTrue(config.vigenciaClimaticaHoras() > 0);

        System.out.println("\n===== CONFIGURACION =====");
        System.out.println("Referencia: " + referencia);
        System.out.println("Vigencia hidraulica: "
                + config.vigenciaHidraulicaDias());
        System.out.println("Vigencia climatica: "
                + config.vigenciaClimaticaHoras());

        List<Embalse> embalses =
                embalseRepository.findAll();

        assertFalse(embalses.isEmpty());

        System.out.println("\n===== VALIDACION HIDRAULICA =====");

        for (Embalse embalse : embalses) {

            LecturaEmbalse lectura = hidraulicaRepository
                    .findTopByEmbalseIdOrderByFechaDesc(
                            embalse.getId())
                    .orElse(null);

            EstadoVigencia resultadoJava =
                    validador.validarHidraulica(
                            lectura,
                            config,
                            referencia.toLocalDate());

            String resultadoSql = jdbc.queryForObject(
                """
                SELECT CASE
                    WHEN l.fecha IS NULL
                        THEN 'NO_DISPONIBLE'
                    WHEN l.fecha > CAST(? AS DATE)
                        THEN 'INVALIDA'
                    WHEN CAST(? AS DATE) - l.fecha > ?
                        THEN 'DESACTUALIZADA'
                    ELSE 'VIGENTE'
                END
                FROM embalse e
                LEFT JOIN LATERAL (
                    SELECT fecha
                    FROM lectura_embalse
                    WHERE id_embalse = e.id_embalse
                    ORDER BY fecha DESC
                    LIMIT 1
                ) l ON TRUE
                WHERE e.id_embalse = ?
                """,
                String.class,
                referencia.toLocalDate(),
                referencia.toLocalDate(),
                config.vigenciaHidraulicaDias(),
                embalse.getId()
            );

            assertEquals(
                    resultadoSql,
                    resultadoJava.name(),
                    embalse.getNombre());

            System.out.printf(
                    "%s | Java: %s | SQL: %s | OK%n",
                    embalse.getNombre(),
                    resultadoJava,
                    resultadoSql);
        }

        System.out.println("\n===== VALIDACION CLIMATICA =====");

        List<LecturaClimatica> lecturas =
                climaticaRepository.findAll();

        assertFalse(lecturas.isEmpty());

        int coincidencias = 0;
        int respaldosConOrigen = 0;
        int respaldosSinOrigen = 0;

        for (LecturaClimatica lectura : lecturas) {

            EstadoVigencia resultadoJava =
                    validador.validarClimatica(
                            lectura, config, referencia);

            String resultadoSql = jdbc.queryForObject(
                """
                SELECT CASE
                    WHEN origen IS NULL
                        OR fecha_hora IS NULL
                        OR fecha_hora > CAST(? AS TIMESTAMP)
                        THEN 'INVALIDA'

                    WHEN origen = 'SIN_HISTORIAL'
                        THEN CASE
                            WHEN fecha_origen_mas_antigua IS NULL
                                THEN 'NO_DISPONIBLE'
                            ELSE 'INVALIDA'
                        END

                    WHEN fecha_origen_mas_antigua IS NULL
                        THEN CASE
                            WHEN origen = 'RESPALDO_HISTORICO'
                                THEN 'NO_DISPONIBLE'
                            ELSE 'INVALIDA'
                        END

                    WHEN fecha_origen_mas_antigua > fecha_hora
                        THEN 'INVALIDA'

                    WHEN origen = 'OPEN_METEO'
                        AND fecha_origen_mas_antigua <> fecha_hora
                        THEN 'INVALIDA'

                    WHEN CAST(? AS TIMESTAMP)
                        - fecha_origen_mas_antigua
                        > ? * INTERVAL '1 hour'
                        THEN 'DESACTUALIZADA'

                    ELSE 'VIGENTE'
                END
                FROM lectura_climatica
                WHERE id_lectura_climatica = ?
                """,
                String.class,
                referencia,
                referencia,
                config.vigenciaClimaticaHoras(),
                lectura.getId()
            );

            assertEquals(
                    resultadoSql,
                    resultadoJava.name(),
                    "Lectura " + lectura.getId());

            coincidencias++;

            if (lectura.getOrigen()
                    == OrigenClimatico.RESPALDO_HISTORICO) {

                if (lectura.getFechaOrigenMasAntigua() == null) {

                    respaldosSinOrigen++;

                    assertEquals(
                            EstadoVigencia.NO_DISPONIBLE,
                            resultadoJava);

                } else {

                    respaldosConOrigen++;

                    assertFalse(
                            lectura.getFechaOrigenMasAntigua()
                                    .isAfter(lectura.getFechaHora()));
                }
            }

            System.out.printf(
                    "ID %d | %s | %s mm | Java: %s | SQL: %s | OK%n",
                    lectura.getId(),
                    lectura.getOrigen(),
                    lectura.getLluvia7dMm(),
                    resultadoJava,
                    resultadoSql);
        }

        assertEquals(lecturas.size(), coincidencias);

        assertTrue(respaldosConOrigen > 0);
        assertTrue(respaldosSinOrigen > 0);

        assertEquals(
                totalHidraulicas,
                hidraulicaRepository.count());

        assertEquals(
                totalClimaticas,
                climaticaRepository.count());

        System.out.println("\n===== RESUMEN DE INTEGRACION =====");
        System.out.println("Embalses validados: " + embalses.size());
        System.out.println("Lecturas climaticas: " + lecturas.size());
        System.out.println("Coincidencias Java/SQL: " + coincidencias);
        System.out.println("Respaldos con origen: " + respaldosConOrigen);
        System.out.println("Respaldos sin origen: " + respaldosSinOrigen);
        System.out.println("Lecturas hidraulicas conservadas: "
                + totalHidraulicas);
        System.out.println("Lecturas climaticas conservadas: "
                + totalClimaticas);
    }
}
