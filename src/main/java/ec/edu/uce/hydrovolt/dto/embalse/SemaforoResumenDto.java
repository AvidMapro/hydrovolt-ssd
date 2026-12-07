package ec.edu.uce.hydrovolt.dto.embalse;

import ec.edu.uce.hydrovolt.model.enums.ColorSemaforo;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SemaforoResumenDto(
        Integer embalseId,
        String nombreEmbalse,
        LocalDate fechaUltimaLectura,
        BigDecimal cotaMsnm,
        BigDecimal aguaUtilHm3,
        BigDecimal perdidaDiariaHm3,
        BigDecimal diasReserva,
        BigDecimal lluvia7dMm,
        boolean lluviaEstimada,
        String tendenciaHidrologica,
        ColorSemaforo color,
        Integer horasCorteMin,
        Integer horasCorteMax,
        String mensajeEstado
) {
}
