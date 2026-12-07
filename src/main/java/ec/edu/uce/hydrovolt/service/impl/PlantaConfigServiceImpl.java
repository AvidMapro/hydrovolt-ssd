package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.planta.AreaRequest;
import ec.edu.uce.hydrovolt.dto.planta.PlantaConfigRequest;
import ec.edu.uce.hydrovolt.model.Area;
import ec.edu.uce.hydrovolt.model.Planta;
import ec.edu.uce.hydrovolt.repository.AreaRepository;
import ec.edu.uce.hydrovolt.repository.GeneradorRepository;
import ec.edu.uce.hydrovolt.repository.PlantaRepository;
import ec.edu.uce.hydrovolt.repository.UpsRepository;
import ec.edu.uce.hydrovolt.service.PlantaConfigService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PlantaConfigServiceImpl implements PlantaConfigService {

    private static final String TODO_MSG = "TODO Sprint 1";

    private final PlantaRepository plantaRepository;
    private final AreaRepository areaRepository;
    private final GeneradorRepository generadorRepository;
    private final UpsRepository upsRepository;

    public PlantaConfigServiceImpl(
            PlantaRepository plantaRepository,
            AreaRepository areaRepository,
            GeneradorRepository generadorRepository,
            UpsRepository upsRepository) {
        this.plantaRepository = plantaRepository;
        this.areaRepository = areaRepository;
        this.generadorRepository = generadorRepository;
        this.upsRepository = upsRepository;
    }

    @Override
    public Planta obtenerPlantaPrincipal() {
        throw new UnsupportedOperationException(TODO_MSG);
    }

    @Override
    public Planta actualizarPlanta(Integer plantaId, PlantaConfigRequest request) {
        throw new UnsupportedOperationException(TODO_MSG);
    }

    @Override
    public List<Area> listarAreasPorPlanta(Integer plantaId) {
        throw new UnsupportedOperationException(TODO_MSG);
    }

    @Override
    public Area guardarArea(AreaRequest request) {
        throw new UnsupportedOperationException(TODO_MSG);
    }
}
