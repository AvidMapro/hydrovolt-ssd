package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.embalse.ReglaSemaforoRequest;
import ec.edu.uce.hydrovolt.dto.embalse.SemaforoResumenDto;
import ec.edu.uce.hydrovolt.model.ReglaSemaforo;
import ec.edu.uce.hydrovolt.repository.EmbalseRepository;
import ec.edu.uce.hydrovolt.repository.LecturaEmbalseRepository;
import ec.edu.uce.hydrovolt.repository.ReglaSemaforoRepository;
import ec.edu.uce.hydrovolt.service.SemaforoService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class SemaforoServiceImpl implements SemaforoService {

    private static final String TODO_MSG = "TODO Sprint 2";

    private final ReglaSemaforoRepository reglaSemaforoRepository;
    private final EmbalseRepository embalseRepository;
    private final LecturaEmbalseRepository lecturaEmbalseRepository;

    public SemaforoServiceImpl(
            ReglaSemaforoRepository reglaSemaforoRepository,
            EmbalseRepository embalseRepository,
            LecturaEmbalseRepository lecturaEmbalseRepository) {
        this.reglaSemaforoRepository = reglaSemaforoRepository;
        this.embalseRepository = embalseRepository;
        this.lecturaEmbalseRepository = lecturaEmbalseRepository;
    }

    @Override
    public ReglaSemaforo clasificarPorDiasReserva(BigDecimal diasReserva) {
        throw new UnsupportedOperationException(TODO_MSG);
    }

    @Override
    public List<SemaforoResumenDto> obtenerEstadoActualEmbalses() {
        throw new UnsupportedOperationException(TODO_MSG);
    }

    @Override
    public List<ReglaSemaforo> listarReglas() {
        throw new UnsupportedOperationException(TODO_MSG);
    }

    @Override
    public ReglaSemaforo actualizarRegla(Integer reglaId, ReglaSemaforoRequest request) {
        throw new UnsupportedOperationException(TODO_MSG);
    }
}
