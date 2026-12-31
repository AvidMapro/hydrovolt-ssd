package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.embalse.ConfiguracionClimaticaDto;
import ec.edu.uce.hydrovolt.exception.BusinessValidationException;
import ec.edu.uce.hydrovolt.model.LecturaClimatica;
import ec.edu.uce.hydrovolt.model.enums.NivelPrecipitacion;
import ec.edu.uce.hydrovolt.model.enums.OrigenClimatico;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Clasifica la precipitacion acumulada de siete dias
 * utilizando los umbrales configurados del semaforo.
 */
@Component
public class ClasificadorPrecipitacion {

    public NivelPrecipitacion clasificar(
            LecturaClimatica lectura,
            ConfiguracionClimaticaDto configuracion
    ) {
        validarConfiguracion(configuracion);

        if (!tieneInformacionDisponible(lectura)) {
            return NivelPrecipitacion.NO_DISPONIBLE;
        }

        BigDecimal lluvia = lectura.getLluvia7dMm();

        if (lluvia.compareTo(
                configuracion.lluviaBajaUmbralMm()) < 0) {

            return NivelPrecipitacion.BAJA;
        }

        if (lluvia.compareTo(
                configuracion.lluviaAltaUmbralMm()) < 0) {

            return NivelPrecipitacion.MEDIA;
        }

        return NivelPrecipitacion.ALTA;
    }

    private boolean tieneInformacionDisponible(
            LecturaClimatica lectura
    ) {
        if (lectura == null
                || lectura.getOrigen() == null
                || lectura.getOrigen() == OrigenClimatico.SIN_HISTORIAL
                || lectura.getLluvia7dMm() == null) {

            return false;
        }

        return lectura.getLluvia7dMm().signum() >= 0;
    }

    private void validarConfiguracion(
            ConfiguracionClimaticaDto configuracion
    ) {
        if (configuracion == null
                || configuracion.lluviaBajaUmbralMm() == null
                || configuracion.lluviaAltaUmbralMm() == null) {

            throw new BusinessValidationException(
                    "Los umbrales climaticos son obligatorios");
        }

        BigDecimal umbralBajo =
                configuracion.lluviaBajaUmbralMm();

        BigDecimal umbralAlto =
                configuracion.lluviaAltaUmbralMm();

        if (umbralBajo.signum() < 0
                || umbralAlto.compareTo(umbralBajo) <= 0) {

            throw new BusinessValidationException(
                    "Los umbrales climaticos no son validos");
        }
    }
}