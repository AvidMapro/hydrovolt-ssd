package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.simulacion.AutonomiaDiagnosticoDto;
import ec.edu.uce.hydrovolt.model.Planta;
import ec.edu.uce.hydrovolt.service.AutonomiaService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class AutonomiaServiceImpl implements AutonomiaService {

    private static final String TODO_MSG = "TODO Sprint 1";

    @Override
    public AutonomiaDiagnosticoDto diagnosticar(Planta planta, BigDecimal consumoTotalKw) {
        throw new UnsupportedOperationException(TODO_MSG);
    }

    @Override
    public BigDecimal calcularConsumoEspecificoInterpolado(Planta planta, BigDecimal porcentajeCarga) {
        throw new UnsupportedOperationException(TODO_MSG);
    }

    @Override
    public BigDecimal calcularMinutosUps(Planta planta, BigDecimal consumoTotalKw) {
        throw new UnsupportedOperationException(TODO_MSG);
    }
}
