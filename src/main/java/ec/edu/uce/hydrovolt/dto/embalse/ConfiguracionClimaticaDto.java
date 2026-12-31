package ec.edu.uce.hydrovolt.dto.embalse;

import java.math.BigDecimal;

public record ConfiguracionClimaticaDto(

        Integer id,
        BigDecimal lluviaBajaUmbralMm,
        BigDecimal lluviaAltaUmbralMm,
        Integer vigenciaHidraulicaDias,
        Integer vigenciaClimaticaHoras

) {
}