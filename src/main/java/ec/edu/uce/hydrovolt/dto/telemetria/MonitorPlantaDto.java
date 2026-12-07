package ec.edu.uce.hydrovolt.dto.telemetria;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record MonitorPlantaDto(
        Integer plantaId,
        String nombrePlanta,
        LocalDateTime ultimaLectura,
        BigDecimal consumoTotalKw,
        BigDecimal potenciaGeneradorKw,
        BigDecimal dieselActualGal,
        BigDecimal capacidadTanqueGal,
        boolean alertaSobrecarga,
        List<LecturaAreaPayload> detalleAreas
) {
}
