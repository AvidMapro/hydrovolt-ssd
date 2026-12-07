package ec.edu.uce.hydrovolt.dto.catalogo;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record GeneradorRequest(
        @NotBlank @Size(max = 40) String marca,
        @NotBlank @Size(max = 60) String modelo,
        @NotNull @DecimalMin("0.01") BigDecimal potenciaKw,
        @NotNull @DecimalMin("0.0300") @DecimalMax("0.1500") BigDecimal consumoGalKwh50,
        @NotNull @DecimalMin("0.0300") @DecimalMax("0.1500") BigDecimal consumoGalKwh75,
        @NotNull @DecimalMin("0.0300") @DecimalMax("0.1500") BigDecimal consumoGalKwh100
) {
}
