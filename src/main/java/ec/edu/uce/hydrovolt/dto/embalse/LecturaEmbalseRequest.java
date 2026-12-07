package ec.edu.uce.hydrovolt.dto.embalse;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LecturaEmbalseRequest(
        @NotNull Integer embalseId,
        @NotNull LocalDate fecha,
        @NotNull BigDecimal cotaMsnm,
        @NotNull @DecimalMin("0.00") BigDecimal caudalEntradaM3s,
        @NotNull @DecimalMin("0.00") BigDecimal caudalSalidaM3s
) {
}
