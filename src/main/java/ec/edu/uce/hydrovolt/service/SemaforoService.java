package ec.edu.uce.hydrovolt.service;

import ec.edu.uce.hydrovolt.dto.embalse.ReglaSemaforoRequest;
import ec.edu.uce.hydrovolt.dto.embalse.SemaforoResumenDto;
import ec.edu.uce.hydrovolt.model.ReglaSemaforo;

import java.math.BigDecimal;
import java.util.List;

public interface SemaforoService {

    ReglaSemaforo clasificarPorDiasReserva(BigDecimal diasReserva);

    List<SemaforoResumenDto> obtenerEstadoActualEmbalses();

    List<ReglaSemaforo> listarReglas();

    ReglaSemaforo actualizarRegla(Integer reglaId, ReglaSemaforoRequest request);
}
