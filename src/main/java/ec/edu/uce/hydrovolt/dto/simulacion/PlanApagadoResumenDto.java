package ec.edu.uce.hydrovolt.dto.simulacion;

import ec.edu.uce.hydrovolt.model.enums.EstadoPlan;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record PlanApagadoResumenDto(
        Long planId,
        Integer plantaId,
        String nombrePlanta,
        LocalDateTime fechaSimulacion,
        LocalDateTime inicioCorte,
        Integer horasCorte,
        BigDecimal autonomiaInicialH,
        BigDecimal autonomiaFinalH,
        BigDecimal autonomiaBateriaMin,
        EstadoPlan estado,
        LocalDateTime horaAgotamiento,
        BigDecimal dieselRestanteGal,
        boolean alertaReabastecimiento,
        List<String> areasApagadas
) {
}
