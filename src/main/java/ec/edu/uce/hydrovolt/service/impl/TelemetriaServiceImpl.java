package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.telemetria.MonitorPlantaDto;
import ec.edu.uce.hydrovolt.dto.telemetria.TelemetriaPayloadRequest;
import ec.edu.uce.hydrovolt.model.AnomaliaLectura;
import ec.edu.uce.hydrovolt.repository.AnomaliaLecturaRepository;
import ec.edu.uce.hydrovolt.repository.AreaRepository;
import ec.edu.uce.hydrovolt.repository.LecturaConsumoAreaRepository;
import ec.edu.uce.hydrovolt.repository.LecturaConsumoRepository;
import ec.edu.uce.hydrovolt.repository.PlantaRepository;
import ec.edu.uce.hydrovolt.service.TelemetriaService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class TelemetriaServiceImpl implements TelemetriaService {

    private static final String TODO_MSG = "TODO Sprint 2";

    private final PlantaRepository plantaRepository;
    private final AreaRepository areaRepository;
    private final LecturaConsumoRepository lecturaConsumoRepository;
    private final LecturaConsumoAreaRepository lecturaConsumoAreaRepository;
    private final AnomaliaLecturaRepository anomaliaLecturaRepository;

    public TelemetriaServiceImpl(
            PlantaRepository plantaRepository,
            AreaRepository areaRepository,
            LecturaConsumoRepository lecturaConsumoRepository,
            LecturaConsumoAreaRepository lecturaConsumoAreaRepository,
            AnomaliaLecturaRepository anomaliaLecturaRepository) {
        this.plantaRepository = plantaRepository;
        this.areaRepository = areaRepository;
        this.lecturaConsumoRepository = lecturaConsumoRepository;
        this.lecturaConsumoAreaRepository = lecturaConsumoAreaRepository;
        this.anomaliaLecturaRepository = anomaliaLecturaRepository;
    }

    @Override
    public void procesarTelemetriaJson(TelemetriaPayloadRequest payload) {
        throw new UnsupportedOperationException(TODO_MSG);
    }

    @Override
    public int procesarTelemetriaCsv(Integer plantaId, MultipartFile archivoCsv) {
        throw new UnsupportedOperationException(TODO_MSG);
    }

    @Override
    public MonitorPlantaDto obtenerMonitorActual(Integer plantaId) {
        throw new UnsupportedOperationException(TODO_MSG);
    }

    @Override
    public Page<AnomaliaLectura> listarAnomalias(Pageable pageable) {
        throw new UnsupportedOperationException(TODO_MSG);
    }
}
