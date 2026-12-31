package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.embalse.ConfiguracionClimaticaDto;
import ec.edu.uce.hydrovolt.dto.embalse.ResultadoMotorSemaforoDto;
import ec.edu.uce.hydrovolt.model.LecturaClimatica;
import ec.edu.uce.hydrovolt.model.LecturaEmbalse;
import ec.edu.uce.hydrovolt.model.enums.ColorSemaforo;
import ec.edu.uce.hydrovolt.model.enums.EstadoVigencia;
import ec.edu.uce.hydrovolt.model.enums.NivelPrecipitacion;

import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class MotorSemaforo {

    private final ValidadorVigencia validadorVigencia;
    private final ClasificadorPrecipitacion clasificadorPrecipitacion;

    public MotorSemaforo(
            ValidadorVigencia validadorVigencia,
            ClasificadorPrecipitacion clasificadorPrecipitacion) {

        this.validadorVigencia = validadorVigencia;
        this.clasificadorPrecipitacion = clasificadorPrecipitacion;
    }

    public ResultadoMotorSemaforoDto evaluar(
            LecturaEmbalse lecturaHidraulica,
            LecturaClimatica lecturaClimatica,
            ColorSemaforo colorHidraulico,
            ConfiguracionClimaticaDto configuracion,
            LocalDateTime fechaReferencia) {

        if (fechaReferencia == null) {
            throw new IllegalArgumentException(
                    "La fecha de referencia es obligatoria");
        }

        EstadoVigencia vigenciaHidraulica =
                validadorVigencia.validarHidraulica(
                        lecturaHidraulica,
                        configuracion,
                        fechaReferencia.toLocalDate());

        EstadoVigencia vigenciaClimatica =
                validadorVigencia.validarClimatica(
                        lecturaClimatica,
                        configuracion,
                        fechaReferencia);

        NivelPrecipitacion nivelPrecipitacion =
                clasificadorPrecipitacion.clasificar(
                        lecturaClimatica,
                        configuracion);

        if (vigenciaClimatica != EstadoVigencia.VIGENTE) {
            nivelPrecipitacion =
                    NivelPrecipitacion.NO_DISPONIBLE;
        }

        boolean lluviaEstimada =
                lecturaClimatica != null
                        && lecturaClimatica.isEstimada();

        if (lecturaHidraulica != null
                && (lecturaHidraulica.getDiasReserva() == null
                || lecturaHidraulica.getDiasReserva().signum() < 0)) {

            vigenciaHidraulica = EstadoVigencia.INVALIDA;
        }

        if (vigenciaHidraulica == EstadoVigencia.NO_DISPONIBLE
                || vigenciaHidraulica == EstadoVigencia.INVALIDA
                || colorHidraulico == null) {

            return new ResultadoMotorSemaforoDto(
                    null,
                    null,
                    vigenciaHidraulica,
                    vigenciaClimatica,
                    nivelPrecipitacion,
                    false,
                    lluviaEstimada,
                    "No existe informacion hidraulica valida para evaluar el riesgo.");
        }

        if (vigenciaHidraulica == EstadoVigencia.DESACTUALIZADA) {

            return new ResultadoMotorSemaforoDto(
                    colorHidraulico,
                    colorHidraulico,
                    vigenciaHidraulica,
                    vigenciaClimatica,
                    nivelPrecipitacion,
                    false,
                    lluviaEstimada,
                    "Informacion hidraulica desactualizada. El color es referencial.");
        }

        ColorSemaforo colorFinal = colorHidraulico;

        if (nivelPrecipitacion == NivelPrecipitacion.BAJA) {
            colorFinal = incrementarRiesgo(colorHidraulico);
        }

        boolean ajusteAplicado =
                colorFinal != colorHidraulico;

        String mensaje = generarMensaje(
                nivelPrecipitacion,
                ajusteAplicado,
                lluviaEstimada);

        return new ResultadoMotorSemaforoDto(
                colorHidraulico,
                colorFinal,
                vigenciaHidraulica,
                vigenciaClimatica,
                nivelPrecipitacion,
                ajusteAplicado,
                lluviaEstimada,
                mensaje);
    }

    private ColorSemaforo incrementarRiesgo(
            ColorSemaforo color) {

        return switch (color) {
            case VERDE -> ColorSemaforo.AMARILLO;
            case AMARILLO -> ColorSemaforo.NARANJA;
            case NARANJA, ROJO -> ColorSemaforo.ROJO;
        };
    }

    private String generarMensaje(
            NivelPrecipitacion nivel,
            boolean ajusteAplicado,
            boolean lluviaEstimada) {

        String mensaje = switch (nivel) {

            case BAJA -> ajusteAplicado
                    ? "Precipitacion baja. Se incrementa el nivel de riesgo."
                    : "Precipitacion baja. Se mantiene el nivel maximo de riesgo.";

            case MEDIA ->
                    "Precipitacion media. Se mantiene el riesgo hidraulico.";

            case ALTA ->
                    "Precipitacion alta. Se mantiene el riesgo hidraulico por precaucion.";

            case NO_DISPONIBLE ->
                    "Informacion climatica no disponible o no vigente. Se utiliza el criterio hidraulico.";
        };

        if (lluviaEstimada
                && nivel != NivelPrecipitacion.NO_DISPONIBLE) {

            mensaje += " La precipitacion corresponde a una estimacion historica.";
        }

        return mensaje;
    }
}