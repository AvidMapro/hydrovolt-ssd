package ec.edu.uce.hydrovolt.dto.simulacion;

import java.math.BigDecimal;

public record AutonomiaDiagnosticoDto(
        BigDecimal consumoTotalKw,
        BigDecimal porcentajeCarga,
        BigDecimal consumoEspecificoGalKwh,
        BigDecimal consumoGalHora,
        BigDecimal autonomiaDieselHoras,
        BigDecimal autonomiaUpsMinutos,
        boolean alcanzaCorte,
        boolean sobrecarga
) {
}
