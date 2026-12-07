package ec.edu.uce.hydrovolt.service;

import ec.edu.uce.hydrovolt.dto.simulacion.PlanApagadoResumenDto;
import ec.edu.uce.hydrovolt.model.PlanApagado;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;

public interface HistorialSimulacionService {

    Page<PlanApagado> buscarHistorial(Integer plantaId, LocalDate fechaInicio, LocalDate fechaFin, Pageable pageable);

    PlanApagadoResumenDto obtenerDetallePlan(Long planId);
}
