package ec.edu.uce.hydrovolt.dto.simulacion;

import ec.edu.uce.hydrovolt.model.enums.PrioridadArea;

import java.math.BigDecimal;

public record PlanAreaEstadoDto(
        Integer areaId,
        String nombreArea,
        PrioridadArea prioridad,
        boolean esCadenaFrio,
        BigDecimal consumoKw,
        boolean apagada,
        Integer ordenApagado,
        boolean requiereAprobacion,
        Boolean aprobada
) {
}