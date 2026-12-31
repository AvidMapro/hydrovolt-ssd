package ec.edu.uce.hydrovolt.dto.embalse;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class ConfiguracionClimaticaRequestTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void inicializarValidador() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void cerrarValidador() {
        factory.close();
    }

    @Test
    @DisplayName("CP-DTO01: Aceptar configuracion inicial")
    void debeAceptarConfiguracionInicial() {

        var request = crearRequest("10.00", "30.00", 2, 24);

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    @DisplayName("CP-DTO02: Rechazar campos nulos")
    void debeRechazarCamposNulos() {

        var request = new ConfiguracionClimaticaRequest(
                null, null, null, null
        );

        assertThat(validator.validate(request))
                .extracting(v -> v.getPropertyPath().toString())
                .containsExactlyInAnyOrder(
                        "lluviaBajaUmbralMm",
                        "lluviaAltaUmbralMm",
                        "vigenciaHidraulicaDias",
                        "vigenciaClimaticaHoras"
                );
    }

    @Test
    @DisplayName("CP-DTO03: Rechazar umbral bajo negativo")
    void debeRechazarUmbralBajoNegativo() {

        var request = crearRequest("-1.00", "30.00", 2, 24);

        verificarCampoInvalido(
                request, "lluviaBajaUmbralMm");
    }

    @Test
    @DisplayName("CP-DTO04: Rechazar umbral alto cero")
    void debeRechazarUmbralAltoCero() {

        var request = crearRequest("0.00", "0.00", 2, 24);

        verificarCampoInvalido(
                request, "lluviaAltaUmbralMm");
    }

    @Test
    @DisplayName("CP-DTO05: Rechazar exceso de decimales")
    void debeRechazarExcesoDecimales() {

        var request = crearRequest(
                "10.123", "30.123", 2, 24);

        verificarCampoInvalido(
                request, "lluviaBajaUmbralMm");

        verificarCampoInvalido(
                request, "lluviaAltaUmbralMm");
    }

    @Test
    @DisplayName("CP-DTO06: Rechazar exceso de enteros")
    void debeRechazarExcesoEnteros() {

        var request = crearRequest(
                "100000.00", "200000.00", 2, 24);

        verificarCampoInvalido(
                request, "lluviaBajaUmbralMm");

        verificarCampoInvalido(
                request, "lluviaAltaUmbralMm");
    }

    @Test
    @DisplayName("CP-DTO07: Rechazar vigencia hidraulica cero")
    void debeRechazarVigenciaHidraulicaCero() {

        var request = crearRequest("10.00", "30.00", 0, 24);

        verificarCampoInvalido(
                request, "vigenciaHidraulicaDias");
    }

    @Test
    @DisplayName("CP-DTO08: Rechazar vigencia climatica negativa")
    void debeRechazarVigenciaClimaticaNegativa() {

        var request = crearRequest("10.00", "30.00", 2, -1);

        verificarCampoInvalido(
                request, "vigenciaClimaticaHoras");
    }

    @Test
    @DisplayName("CP-DTO09: Aceptar valores minimos")
    void debeAceptarValoresMinimos() {

        var request = crearRequest("0.00", "0.01", 1, 1);

        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    @DisplayName("CP-DTO10: Aceptar limites de precision")
    void debeAceptarLimitesPrecision() {

        var request = crearRequest(
                "99999.98", "99999.99", 2, 24);

        assertThat(validator.validate(request)).isEmpty();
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

    private void verificarCampoInvalido(
            ConfiguracionClimaticaRequest request,
            String campo
    ) {
        assertThat(validator.validate(request))
                .extracting(v -> v.getPropertyPath().toString())
                .contains(campo);
    }
}