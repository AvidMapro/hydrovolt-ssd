package ec.edu.uce.hydrovolt.dto.embalse;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record ConfiguracionClimaticaRequest(

        @NotNull(message = "El umbral de lluvia baja es obligatorio")
        @DecimalMin(
                value = "0.00",
                message = "El umbral de lluvia baja no puede ser negativo"
        )
        @Digits(
                integer = 5,
                fraction = 2,
                message = "El umbral debe tener hasta cinco enteros y dos decimales"
        )
        BigDecimal lluviaBajaUmbralMm,

        @NotNull(message = "El umbral de lluvia alta es obligatorio")
        @DecimalMin(
                value = "0.01",
                message = "El umbral de lluvia alta debe ser mayor a cero"
        )
        @Digits(
                integer = 5,
                fraction = 2,
                message = "El umbral debe tener hasta cinco enteros y dos decimales"
        )
        BigDecimal lluviaAltaUmbralMm,

        @NotNull(message = "La vigencia hidraulica es obligatoria")
        @Min(
                value = 1,
                message = "La vigencia hidraulica debe ser de al menos un dia"
        )
        Integer vigenciaHidraulicaDias,

        @NotNull(message = "La vigencia climatica es obligatoria")
        @Min(
                value = 1,
                message = "La vigencia climatica debe ser de al menos una hora"
        )
        Integer vigenciaClimaticaHoras

) {
}