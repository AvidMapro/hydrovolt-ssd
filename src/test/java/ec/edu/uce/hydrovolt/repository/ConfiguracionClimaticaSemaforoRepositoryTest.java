package ec.edu.uce.hydrovolt.repository;

import ec.edu.uce.hydrovolt.model.ConfiguracionClimaticaSemaforo;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:config_clima_test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.flyway.enabled=true"
})
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class ConfiguracionClimaticaSemaforoRepositoryTest {

    @Autowired
    private ConfiguracionClimaticaSemaforoRepository repository;

    @Autowired
    private EntityManager entityManager;

    @Test
    @DisplayName("CP-CC01: Recuperar configuracion inicial")
    void debeRecuperarConfiguracionInicial() {

        ConfiguracionClimaticaSemaforo configuracion =
                obtenerConfiguracion();

        assertThat(configuracion.getId()).isEqualTo(1);

        assertThat(configuracion.getLluviaBajaUmbralMm())
                .isEqualByComparingTo("10.00");

        assertThat(configuracion.getLluviaAltaUmbralMm())
                .isEqualByComparingTo("30.00");

        assertThat(configuracion.getVigenciaHidraulicaDias())
                .isEqualTo(2);

        assertThat(configuracion.getVigenciaClimaticaHoras())
                .isEqualTo(24);
    }

    @Test
    @DisplayName("CP-CC02: Actualizar configuracion valida")
    void debeActualizarConfiguracionValida() {

        ConfiguracionClimaticaSemaforo configuracion =
                obtenerConfiguracion();

        configuracion.setLluviaBajaUmbralMm(
                new BigDecimal("15.00"));

        configuracion.setLluviaAltaUmbralMm(
                new BigDecimal("40.00"));

        configuracion.setVigenciaHidraulicaDias(3);
        configuracion.setVigenciaClimaticaHoras(48);

        repository.saveAndFlush(configuracion);

        entityManager.clear();

        ConfiguracionClimaticaSemaforo actualizada =
                obtenerConfiguracion();

        assertThat(actualizada.getLluviaBajaUmbralMm())
                .isEqualByComparingTo("15.00");

        assertThat(actualizada.getLluviaAltaUmbralMm())
                .isEqualByComparingTo("40.00");

        assertThat(actualizada.getVigenciaHidraulicaDias())
                .isEqualTo(3);

        assertThat(actualizada.getVigenciaClimaticaHoras())
                .isEqualTo(48);

        assertThat(repository.count()).isEqualTo(1L);
    }

    @Test
    @DisplayName("CP-CC03: Verificar configuracion unica")
    void debeExistirUnaSolaConfiguracion() {

        assertThat(repository.count()).isEqualTo(1L);

        assertThat(repository.existsById(1)).isTrue();
    }

    @Test
    @DisplayName("CP-CC04: Rechazar lluvia negativa")
    void debeRechazarUmbralNegativo() {

        ConfiguracionClimaticaSemaforo configuracion =
                obtenerConfiguracion();

        configuracion.setLluviaBajaUmbralMm(
                new BigDecimal("-1.00"));

        assertThatThrownBy(
                () -> repository.saveAndFlush(configuracion)
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("CP-CC05: Rechazar umbrales iguales")
    void debeRechazarUmbralesIguales() {

        ConfiguracionClimaticaSemaforo configuracion =
                obtenerConfiguracion();

        configuracion.setLluviaAltaUmbralMm(
                configuracion.getLluviaBajaUmbralMm());

        assertThatThrownBy(
                () -> repository.saveAndFlush(configuracion)
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("CP-CC06: Rechazar vigencia hidraulica cero")
    void debeRechazarVigenciaHidraulicaCero() {

        ConfiguracionClimaticaSemaforo configuracion =
                obtenerConfiguracion();

        configuracion.setVigenciaHidraulicaDias(0);

        assertThatThrownBy(
                () -> repository.saveAndFlush(configuracion)
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("CP-CC07: Rechazar vigencia climatica cero")
    void debeRechazarVigenciaClimaticaCero() {

        ConfiguracionClimaticaSemaforo configuracion =
                obtenerConfiguracion();

        configuracion.setVigenciaClimaticaHoras(0);

        assertThatThrownBy(
                () -> repository.saveAndFlush(configuracion)
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("CP-CC08: Rechazar identificador diferente de uno")
    void debeRechazarConfiguracionAdicional() {

        ConfiguracionClimaticaSemaforo configuracion =
                new ConfiguracionClimaticaSemaforo();

        configuracion.setId(2);

        configuracion.setLluviaBajaUmbralMm(
                new BigDecimal("10.00"));

        configuracion.setLluviaAltaUmbralMm(
                new BigDecimal("30.00"));

        configuracion.setVigenciaHidraulicaDias(2);
        configuracion.setVigenciaClimaticaHoras(24);

        assertThatThrownBy(
                () -> repository.saveAndFlush(configuracion)
        ).isInstanceOf(DataIntegrityViolationException.class);
    }

    private ConfiguracionClimaticaSemaforo obtenerConfiguracion() {

        return repository.findById(1).orElseThrow();
    }
}