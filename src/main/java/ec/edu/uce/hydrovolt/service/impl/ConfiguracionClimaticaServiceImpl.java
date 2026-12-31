package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.embalse.ConfiguracionClimaticaDto;
import ec.edu.uce.hydrovolt.dto.embalse.ConfiguracionClimaticaRequest;
import ec.edu.uce.hydrovolt.exception.BusinessValidationException;
import ec.edu.uce.hydrovolt.model.ConfiguracionClimaticaSemaforo;
import ec.edu.uce.hydrovolt.repository.ConfiguracionClimaticaSemaforoRepository;
import ec.edu.uce.hydrovolt.service.ConfiguracionClimaticaService;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ConfiguracionClimaticaServiceImpl
        implements ConfiguracionClimaticaService {

    private static final Integer ID_CONFIGURACION = 1;

    private final ConfiguracionClimaticaSemaforoRepository repositorio;
    private final Validator validator;

    public ConfiguracionClimaticaServiceImpl(
            ConfiguracionClimaticaSemaforoRepository repositorio,
            Validator validator
    ) {
        this.repositorio = repositorio;
        this.validator = validator;
    }

    @Override
    @Transactional(readOnly = true)
    public ConfiguracionClimaticaDto obtenerConfiguracion() {

        return convertirDto(buscarConfiguracion());
    }

    @Override
    @Transactional
    public ConfiguracionClimaticaDto actualizarConfiguracion(
            ConfiguracionClimaticaRequest request
    ) {
        validarSolicitud(request);

        ConfiguracionClimaticaSemaforo configuracion =
                buscarConfiguracion();

        configuracion.setLluviaBajaUmbralMm(
                request.lluviaBajaUmbralMm());

        configuracion.setLluviaAltaUmbralMm(
                request.lluviaAltaUmbralMm());

        configuracion.setVigenciaHidraulicaDias(
                request.vigenciaHidraulicaDias());

        configuracion.setVigenciaClimaticaHoras(
                request.vigenciaClimaticaHoras());

        ConfiguracionClimaticaSemaforo actualizada =
                repositorio.save(configuracion);

        return convertirDto(actualizada);
    }

    private ConfiguracionClimaticaSemaforo buscarConfiguracion() {

        return repositorio.findById(ID_CONFIGURACION)
                .orElseThrow(() -> new BusinessValidationException(
                        "No existe la configuracion climatica del semaforo"));
    }

    private void validarSolicitud(
            ConfiguracionClimaticaRequest request
    ) {
        if (request == null) {
            throw new BusinessValidationException(
                    "La configuracion climatica es obligatoria");
        }

        Set<ConstraintViolation<ConfiguracionClimaticaRequest>>
                violaciones = validator.validate(request);

        if (!violaciones.isEmpty()) {

            String mensaje = violaciones.stream()
                    .map(ConstraintViolation::getMessage)
                    .distinct()
                    .sorted()
                    .collect(Collectors.joining("; "));

            throw new BusinessValidationException(mensaje);
        }

        if (request.lluviaAltaUmbralMm()
                .compareTo(request.lluviaBajaUmbralMm()) <= 0) {

            throw new BusinessValidationException(
                    "El umbral de lluvia alta debe ser mayor que el umbral de lluvia baja");
        }
    }

    private ConfiguracionClimaticaDto convertirDto(
            ConfiguracionClimaticaSemaforo configuracion
    ) {
        return new ConfiguracionClimaticaDto(
                configuracion.getId(),
                configuracion.getLluviaBajaUmbralMm(),
                configuracion.getLluviaAltaUmbralMm(),
                configuracion.getVigenciaHidraulicaDias(),
                configuracion.getVigenciaClimaticaHoras()
        );
    }
}