package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.embalse.PronosticoLluviaDto;
import ec.edu.uce.hydrovolt.repository.EmbalseRepository;
import ec.edu.uce.hydrovolt.repository.LecturaEmbalseRepository;
import ec.edu.uce.hydrovolt.service.OpenMeteoClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class OpenMeteoClientImpl implements OpenMeteoClient {

    private static final String TODO_MSG = "TODO Sprint 2";

    private final RestClient openMeteoRestClient;
    private final EmbalseRepository embalseRepository;
    private final LecturaEmbalseRepository lecturaEmbalseRepository;

    public OpenMeteoClientImpl(
            @Qualifier("openMeteoRestClient") RestClient openMeteoRestClient,
            EmbalseRepository embalseRepository,
            LecturaEmbalseRepository lecturaEmbalseRepository) {
        this.openMeteoRestClient = openMeteoRestClient;
        this.embalseRepository = embalseRepository;
        this.lecturaEmbalseRepository = lecturaEmbalseRepository;
    }

    @Override
    public PronosticoLluviaDto consultarPronostico7Dias(Integer embalseId) {
        throw new UnsupportedOperationException(TODO_MSG);
    }
}
