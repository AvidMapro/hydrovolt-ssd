package ec.edu.uce.hydrovolt.dto.planta;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record PlantaConfigRequest(
        @NotBlank @Size(max = 100) String nombre,
        @NotBlank @Size(min = 13, max = 13) String ruc,
        @NotNull @DecimalMin("0.01") BigDecimal capacidadTanqueGal,
        @NotNull @DecimalMin("0.00") BigDecimal dieselActualGal,
        @NotNull Integer generadorId,
        Integer upsId
) {
}
