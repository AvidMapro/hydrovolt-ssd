package ec.edu.uce.hydrovolt.service;

import ec.edu.uce.hydrovolt.dto.simulacion.AprobacionP2Request;
import ec.edu.uce.hydrovolt.dto.simulacion.PlanApagadoResumenDto;
import ec.edu.uce.hydrovolt.dto.simulacion.PlanAreaEstadoDto;
import ec.edu.uce.hydrovolt.dto.simulacion.SimulacionRequest;

import java.util.List;

public interface DeslastreService {

    PlanApagadoResumenDto simularPlanApagado(SimulacionRequest request, String username);

    PlanApagadoResumenDto aprobarAreasP2(AprobacionP2Request request, String username);

    PlanApagadoResumenDto obtenerResumenPlan(Long planId);

    List<PlanAreaEstadoDto> listarDetalleAreasPlan(Long planId);
}