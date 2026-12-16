package ec.edu.uce.hydrovolt.service;

import ec.edu.uce.hydrovolt.dto.simulacion.AutonomiaDiagnosticoDto;
import ec.edu.uce.hydrovolt.model.Planta;

import java.math.BigDecimal;

public interface AutonomiaService {

    AutonomiaDiagnosticoDto diagnosticar(Planta planta, BigDecimal consumoTotalKw);

    AutonomiaDiagnosticoDto diagnosticar(Planta planta, BigDecimal consumoTotalKw, int horasCorte);

    BigDecimal calcularConsumoEspecificoInterpolado(Planta planta, BigDecimal porcentajeCarga);

    BigDecimal calcularMinutosUps(Planta planta, BigDecimal consumoTotalKw);
}
