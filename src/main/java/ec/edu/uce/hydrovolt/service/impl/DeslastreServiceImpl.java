package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.simulacion.AprobacionP2Request;
import ec.edu.uce.hydrovolt.dto.simulacion.PlanApagadoResumenDto;
import ec.edu.uce.hydrovolt.dto.simulacion.SimulacionRequest;
import ec.edu.uce.hydrovolt.repository.AreaRepository;
import ec.edu.uce.hydrovolt.repository.PlanApagadoRepository;
import ec.edu.uce.hydrovolt.repository.PlanAreaRepository;
import ec.edu.uce.hydrovolt.repository.PlantaRepository;
import ec.edu.uce.hydrovolt.repository.UsuarioRepository;
import ec.edu.uce.hydrovolt.service.AutonomiaService;
import ec.edu.uce.hydrovolt.service.DeslastreService;
import org.springframework.stereotype.Service;

@Service
public class DeslastreServiceImpl implements DeslastreService {

    private static final String TODO_MSG = "TODO Sprint 2";

    private final PlantaRepository plantaRepository;
    private final AreaRepository areaRepository;
    private final UsuarioRepository usuarioRepository;
    private final PlanApagadoRepository planApagadoRepository;
    private final PlanAreaRepository planAreaRepository;
    private final AutonomiaService autonomiaService;

    public DeslastreServiceImpl(
            PlantaRepository plantaRepository,
            AreaRepository areaRepository,
            UsuarioRepository usuarioRepository,
            PlanApagadoRepository planApagadoRepository,
            PlanAreaRepository planAreaRepository,
            AutonomiaService autonomiaService) {
        this.plantaRepository = plantaRepository;
        this.areaRepository = areaRepository;
        this.usuarioRepository = usuarioRepository;
        this.planApagadoRepository = planApagadoRepository;
        this.planAreaRepository = planAreaRepository;
        this.autonomiaService = autonomiaService;
    }

    @Override
    public PlanApagadoResumenDto simularPlanApagado(SimulacionRequest request, String username) {
        throw new UnsupportedOperationException(TODO_MSG);
    }

    @Override
    public PlanApagadoResumenDto aprobarAreasP2(AprobacionP2Request request, String username) {
        throw new UnsupportedOperationException(TODO_MSG);
    }
}
