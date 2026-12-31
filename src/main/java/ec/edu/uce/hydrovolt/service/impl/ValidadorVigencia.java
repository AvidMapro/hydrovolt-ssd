package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.embalse.ConfiguracionClimaticaDto;
import ec.edu.uce.hydrovolt.model.LecturaClimatica;
import ec.edu.uce.hydrovolt.model.LecturaEmbalse;
import ec.edu.uce.hydrovolt.model.enums.EstadoVigencia;
import ec.edu.uce.hydrovolt.model.enums.OrigenClimatico;

import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Determina la vigencia temporal de las lecturas utilizadas
 * por el motor del semaforo.
 */
@Component
public class ValidadorVigencia {

    public EstadoVigencia validarHidraulica(
            LecturaEmbalse lectura,
            ConfiguracionClimaticaDto configuracion,
            LocalDate fechaReferencia) {

        validarConfiguracion(configuracion);

        if (fechaReferencia == null) {
            throw new IllegalArgumentException(
                    "La fecha de referencia es obligatoria"
            );
        }

        if (lectura == null) {
            return EstadoVigencia.NO_DISPONIBLE;
        }

        LocalDate fechaLectura = lectura.getFecha();

        if (fechaLectura == null
                || fechaLectura.isAfter(fechaReferencia)) {

            return EstadoVigencia.INVALIDA;
        }

        long antiguedadDias = ChronoUnit.DAYS.between(
                fechaLectura,
                fechaReferencia
        );

        if (antiguedadDias
                > configuracion.vigenciaHidraulicaDias()) {

            return EstadoVigencia.DESACTUALIZADA;
        }

        return EstadoVigencia.VIGENTE;
    }

    public EstadoVigencia validarClimatica(
            LecturaClimatica lectura,
            ConfiguracionClimaticaDto configuracion,
            LocalDateTime fechaReferencia) {

        validarConfiguracion(configuracion);

        if (fechaReferencia == null) {
            throw new IllegalArgumentException(
                    "La fecha de referencia es obligatoria"
            );
        }

        if (lectura == null) {
            return EstadoVigencia.NO_DISPONIBLE;
        }

        OrigenClimatico origen = lectura.getOrigen();

        if (origen == null) {
            return EstadoVigencia.INVALIDA;
        }

        LocalDateTime fechaRegistro =
                lectura.getFechaHora();

        LocalDateTime fechaOrigen =
                lectura.getFechaOrigenMasAntigua();

        if (fechaRegistro == null
                || fechaRegistro.isAfter(fechaReferencia)) {

            return EstadoVigencia.INVALIDA;
        }

        if (origen == OrigenClimatico.SIN_HISTORIAL) {

            return fechaOrigen == null
                    ? EstadoVigencia.NO_DISPONIBLE
                    : EstadoVigencia.INVALIDA;
        }

        if (fechaOrigen == null) {

            return origen == OrigenClimatico.RESPALDO_HISTORICO
                    ? EstadoVigencia.NO_DISPONIBLE
                    : EstadoVigencia.INVALIDA;
        }

        if (fechaOrigen.isAfter(fechaRegistro)) {

            return EstadoVigencia.INVALIDA;
        }

        if (origen == OrigenClimatico.OPEN_METEO
                && !fechaOrigen.equals(fechaRegistro)) {

            return EstadoVigencia.INVALIDA;
        }

        Duration antiguedad = Duration.between(
                fechaOrigen,
                fechaReferencia
        );

        Duration vigenciaPermitida = Duration.ofHours(
                configuracion.vigenciaClimaticaHoras()
        );

        if (antiguedad.compareTo(vigenciaPermitida) > 0) {
            return EstadoVigencia.DESACTUALIZADA;
        }

        return EstadoVigencia.VIGENTE;
    }

    private void validarConfiguracion(
            ConfiguracionClimaticaDto configuracion) {

        if (configuracion == null
                || configuracion.vigenciaHidraulicaDias() == null
                || configuracion.vigenciaClimaticaHoras() == null
                || configuracion.vigenciaHidraulicaDias() <= 0
                || configuracion.vigenciaClimaticaHoras() <= 0) {

            throw new IllegalArgumentException(
                    "La configuracion de vigencia es invalida"
            );
        }
    }
}
