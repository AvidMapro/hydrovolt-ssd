package ec.edu.uce.hydrovolt.service;

import ec.edu.uce.hydrovolt.dto.embalse.ConfiguracionClimaticaDto;
import ec.edu.uce.hydrovolt.dto.embalse.ConfiguracionClimaticaRequest;

public interface ConfiguracionClimaticaService {

    ConfiguracionClimaticaDto obtenerConfiguracion();

    ConfiguracionClimaticaDto actualizarConfiguracion(
            ConfiguracionClimaticaRequest request
    );
}