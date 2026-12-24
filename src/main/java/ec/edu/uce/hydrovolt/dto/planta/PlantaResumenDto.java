package ec.edu.uce.hydrovolt.dto.planta;

import ec.edu.uce.hydrovolt.model.Planta;

import java.math.BigDecimal;

public record PlantaResumenDto(
        Planta planta,
        BigDecimal totalP1Kw,
        BigDecimal totalP2Kw,
        BigDecimal totalP3Kw,
        BigDecimal totalP4Kw,
        BigDecimal consumoTotalKw,
        BigDecimal capacidadGeneradorKw,
        BigDecimal porcentajeCarga,
        BigDecimal porcentajeTanque,
        boolean dieselBajo,
        boolean sobrecargaTotal,
        boolean alertaSobrecargaP1,
        String mensajeAlertaP1
) {
}
