package ec.edu.uce.hydrovolt.dto.embalse;

import ec.edu.uce.hydrovolt.model.enums.ColorSemaforo;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record ReglaSemaforoRequest(
        @NotNull ColorSemaforo color,
        @NotNull @DecimalMin("0.00") BigDecimal diasMin,
        BigDecimal diasMax,
        @NotNull @Min(0) Integer horasCorteMin,
        @NotNull @Min(0) Integer horasCorteMax
) {
}
