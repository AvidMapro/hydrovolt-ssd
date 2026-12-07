package ec.edu.uce.hydrovolt.dto.planta;

import ec.edu.uce.hydrovolt.model.enums.PrioridadArea;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record AreaRequest(
        @NotNull Integer plantaId,
        @NotBlank @Size(max = 100) String nombre,
        @NotNull @DecimalMin("0.00") BigDecimal consumoKw,
        @NotNull PrioridadArea prioridad,
        boolean esCadenaFrio
) {
}
