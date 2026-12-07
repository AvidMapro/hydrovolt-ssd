package ec.edu.uce.hydrovolt.service;

import ec.edu.uce.hydrovolt.dto.embalse.PronosticoLluviaDto;

public interface OpenMeteoClient {

    PronosticoLluviaDto consultarPronostico7Dias(Integer embalseId);
}
