package ec.edu.uce.hydrovolt.dto.telemetria;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record LecturaAreaPayload(
        @NotNull Integer areaId,
        @NotNull BigDecimal consumoKw,
        BigDecimal factorPotencia
) {
}
