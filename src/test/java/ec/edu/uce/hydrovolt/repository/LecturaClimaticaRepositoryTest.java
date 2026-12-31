package ec.edu.uce.hydrovolt.repository;

import ec.edu.uce.hydrovolt.model.Embalse;
import ec.edu.uce.hydrovolt.model.LecturaClimatica;
import ec.edu.uce.hydrovolt.model.enums.OrigenClimatico;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:clima_test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=validate",
    "spring.flyway.enabled=true"
})
@AutoConfigureTestDatabase(
    replace = AutoConfigureTestDatabase.Replace.NONE
)
class LecturaClimaticaRepositoryTest {

    @Autowired
    private LecturaClimaticaRepository repositorio;

    @Autowired
    private EmbalseRepository embalseRepository;

    private static final LocalDateTime FECHA_BASE =
            LocalDateTime.of(2026, 12, 29, 10, 0);

    // CP-01: Almacenamiento de un pronostico.
    @Test
    void debeGuardarPronostico() {

        LecturaClimatica lectura = guardar(
                1, "77.50", 0,
                OrigenClimatico.OPEN_METEO
        );

        assertNotNull(lectura.getId());

        LecturaClimatica recuperada = repositorio
                .findById(lectura.getId())
                .orElseThrow();

        assertEquals(
                new BigDecimal("77.50"),
                recuperada.getLluvia7dMm()
        );

        assertEquals(1, recuperada.getEmbalse().getId());
        assertFalse(recuperada.isEstimada());

        assertEquals(
                OrigenClimatico.OPEN_METEO,
                recuperada.getOrigen()
        );
    }

    // CP-02: Recuperacion del registro mas reciente.
    @Test
    void debeRecuperarRegistroMasReciente() {

        guardar(1, "20.00", 0,
                OrigenClimatico.OPEN_METEO);

        guardar(1, "40.00", 1,
                OrigenClimatico.OPEN_METEO);

        LecturaClimatica reciente = repositorio
                .findTopByEmbalseIdOrderByFechaHoraDescIdDesc(1)
                .orElseThrow();

        assertEquals(
                new BigDecimal("40.00"),
                reciente.getLluvia7dMm()
        );
    }

    // CP-03: Recuperacion de los ultimos cinco registros.
    @Test
    void debeRecuperarUltimosCincoPronosticos() {

        for (int i = 1; i <= 6; i++) {

            guardar(
                    1,
                    i + ".00",
                    i,
                    OrigenClimatico.OPEN_METEO
            );
        }

        List<LecturaClimatica> resultado = repositorio
                .findTop5ByEmbalseIdAndOrigenOrderByFechaHoraDescIdDesc(
                        1, OrigenClimatico.OPEN_METEO
                );

        assertEquals(5, resultado.size());

        assertEquals(
                new BigDecimal("6.00"),
                resultado.get(0).getLluvia7dMm()
        );

        assertEquals(
                new BigDecimal("2.00"),
                resultado.get(4).getLluvia7dMm()
        );
    }

    // CP-04: Separacion de los embalses.
    @Test
    void debeSepararPronosticosPorEmbalse() {

        guardar(1, "30.00", 0,
                OrigenClimatico.OPEN_METEO);

        guardar(2, "80.00", 1,
                OrigenClimatico.OPEN_METEO);

        List<LecturaClimatica> mazar = repositorio
                .findTop5ByEmbalseIdAndOrigenOrderByFechaHoraDescIdDesc(
                        1, OrigenClimatico.OPEN_METEO
                );

        assertEquals(1, mazar.size());

        assertEquals(
                new BigDecimal("30.00"),
                mazar.get(0).getLluvia7dMm()
        );
    }

    // CP-05: Exclusion de registros estimados.
    @Test
    void debeExcluirRegistrosEstimadosDelHistorial() {

        guardar(1, "60.00", 0,
                OrigenClimatico.OPEN_METEO);

        guardar(1, "45.00", 1,
                OrigenClimatico.RESPALDO_HISTORICO);

        guardar(1, "0.00", 2,
                OrigenClimatico.SIN_HISTORIAL);

        List<LecturaClimatica> resultado = repositorio
                .findTop5ByEmbalseIdAndOrigenOrderByFechaHoraDescIdDesc(
                        1, OrigenClimatico.OPEN_METEO
                );

        assertEquals(1, resultado.size());

        assertEquals(
                new BigDecimal("60.00"),
                resultado.get(0).getLluvia7dMm()
        );

        assertFalse(resultado.get(0).isEstimada());
    }

    private LecturaClimatica guardar(
            Integer embalseId,
            String lluvia,
            int horas,
            OrigenClimatico origen) {

        Embalse embalse = embalseRepository
                .findById(embalseId)
                .orElseThrow();

        LecturaClimatica lectura = new LecturaClimatica();

        lectura.setEmbalse(embalse);
        lectura.setFechaHora(FECHA_BASE.plusHours(horas));
        lectura.setLluvia7dMm(new BigDecimal(lluvia));
        lectura.setOrigen(origen);

        lectura.setEstimada(
                origen != OrigenClimatico.OPEN_METEO
        );

        return repositorio.saveAndFlush(lectura);
    }
}
