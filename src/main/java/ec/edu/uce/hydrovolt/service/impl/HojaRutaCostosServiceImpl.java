package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.simulacion.HojaRutaDto;
import ec.edu.uce.hydrovolt.repository.PlanApagadoRepository;
import ec.edu.uce.hydrovolt.repository.PlanAreaRepository;
import ec.edu.uce.hydrovolt.service.HojaRutaCostosService;
import org.springframework.stereotype.Service;

@Service
public class HojaRutaCostosServiceImpl implements HojaRutaCostosService {

    private static final String TODO_MSG = "TODO Sprint 3";

    private final PlanApagadoRepository planApagadoRepository;
    private final PlanAreaRepository planAreaRepository;

    public HojaRutaCostosServiceImpl(
            PlanApagadoRepository planApagadoRepository,
            PlanAreaRepository planAreaRepository) {
        this.planApagadoRepository = planApagadoRepository;
        this.planAreaRepository = planAreaRepository;
    }

    @Override
    public HojaRutaDto generarHojaRuta(Long planId) {
        throw new UnsupportedOperationException(TODO_MSG);
    }
}
