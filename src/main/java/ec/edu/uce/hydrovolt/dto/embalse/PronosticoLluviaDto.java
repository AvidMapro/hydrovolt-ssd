package ec.edu.uce.hydrovolt.dto.embalse;

import java.math.BigDecimal;

public record PronosticoLluviaDto(
        BigDecimal lluvia7dMm,
        boolean estimada,
        String tendencia
) {
}
