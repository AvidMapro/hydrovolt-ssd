package ec.edu.uce.hydrovolt.dto.simulacion;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SimulacionRequest(
        @NotNull Integer plantaId,
        @NotNull LocalDateTime inicioCorte,
        @NotNull @Min(1) @Max(24) Integer horasCorte,
        @NotNull @DecimalMin("0.0001") BigDecimal tarifaKwh,
        @NotNull @DecimalMin("0.01") BigDecimal precioGalon
) {
}
