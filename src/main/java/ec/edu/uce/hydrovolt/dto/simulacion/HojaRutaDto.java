package ec.edu.uce.hydrovolt.dto.simulacion;

import java.math.BigDecimal;
import java.util.List;

public record HojaRutaDto(
        Long planId,
        List<String> pasosTecnico,
        BigDecimal costoDieselUsd,
        BigDecimal costoRedUsd,
        BigDecimal diferenciaUsd,
        BigDecimal galonesAhorrados,
        BigDecimal dieselRestanteGal,
        boolean requiereReabastecimiento
) {
}
