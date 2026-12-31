package ec.edu.uce.hydrovolt.dto.embalse;

import ec.edu.uce.hydrovolt.model.enums.ColorSemaforo;
import ec.edu.uce.hydrovolt.model.enums.EstadoVigencia;
import ec.edu.uce.hydrovolt.model.enums.NivelPrecipitacion;

public record ResultadoMotorSemaforoDto(

        ColorSemaforo colorHidraulico,
        ColorSemaforo colorFinal,
        EstadoVigencia vigenciaHidraulica,
        EstadoVigencia vigenciaClimatica,
        NivelPrecipitacion nivelPrecipitacion,
        boolean ajusteClimaticoAplicado,
        boolean lluviaEstimada,
        String mensaje

) {
}