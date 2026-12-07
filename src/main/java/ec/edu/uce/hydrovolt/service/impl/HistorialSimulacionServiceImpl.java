package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.simulacion.PlanApagadoResumenDto;
import ec.edu.uce.hydrovolt.model.PlanApagado;
import ec.edu.uce.hydrovolt.repository.PlanApagadoRepository;
import ec.edu.uce.hydrovolt.repository.PlanAreaRepository;
import ec.edu.uce.hydrovolt.service.HistorialSimulacionService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
public class HistorialSimulacionServiceImpl implements HistorialSimulacionService {

    private static final String TODO_MSG = "TODO Sprint 3";

    private final PlanApagadoRepository planApagadoRepository;
    private final PlanAreaRepository planAreaRepository;

    public HistorialSimulacionServiceImpl(
            PlanApagadoRepository planApagadoRepository,
            PlanAreaRepository planAreaRepository) {
        this.planApagadoRepository = planApagadoRepository;
        this.planAreaRepository = planAreaRepository;
    }

    @Override
    public Page<PlanApagado> buscarHistorial(
            Integer plantaId, LocalDate fechaInicio, LocalDate fechaFin, Pageable pageable) {
        throw new UnsupportedOperationException(TODO_MSG);
    }

    @Override
    public PlanApagadoResumenDto obtenerDetallePlan(Long planId) {
        throw new UnsupportedOperationException(TODO_MSG);
    }
}
