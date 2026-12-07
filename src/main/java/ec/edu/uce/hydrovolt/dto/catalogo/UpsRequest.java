package ec.edu.uce.hydrovolt.dto.catalogo;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record UpsRequest(
        @NotBlank @Size(max = 40) String marca,
        @NotBlank @Size(max = 60) String modelo,
        @NotNull @DecimalMin("0.01") BigDecimal capacidadWh,
        @NotNull @DecimalMin("0.50") @DecimalMax("0.99") BigDecimal eficiencia
) {
}
