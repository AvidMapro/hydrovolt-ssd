package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.embalse.ReglaSemaforoRequest;
import ec.edu.uce.hydrovolt.dto.embalse.SemaforoResumenDto;
import ec.edu.uce.hydrovolt.model.ReglaSemaforo;
import ec.edu.uce.hydrovolt.repository.EmbalseRepository;
import ec.edu.uce.hydrovolt.repository.LecturaEmbalseRepository;
import ec.edu.uce.hydrovolt.repository.ReglaSemaforoRepository;
import ec.edu.uce.hydrovolt.service.SemaforoService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ec.edu.uce.hydrovolt.exception.BusinessValidationException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class SemaforoServiceImpl implements SemaforoService {

    private static final String TODO_MSG = "TODO Sprint 2";

    private final ReglaSemaforoRepository reglaSemaforoRepository;
    private final EmbalseRepository embalseRepository;
    private final LecturaEmbalseRepository lecturaEmbalseRepository;

    public SemaforoServiceImpl(
            ReglaSemaforoRepository reglaSemaforoRepository,
            EmbalseRepository embalseRepository,
            LecturaEmbalseRepository lecturaEmbalseRepository) {
        this.reglaSemaforoRepository = reglaSemaforoRepository;
        this.embalseRepository = embalseRepository;
        this.lecturaEmbalseRepository = lecturaEmbalseRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public ReglaSemaforo clasificarPorDiasReserva(
            BigDecimal diasReserva) {

        if (diasReserva == null || diasReserva.signum() < 0) {
            throw new BusinessValidationException(
                    "Los dias de reserva deben ser mayores o iguales a cero");
        }

        BigDecimal dias = diasReserva.setScale(
                2, RoundingMode.HALF_UP);

        return reglaSemaforoRepository
                .findAllByOrderByDiasMinDesc()
                .stream()
                .filter(regla -> perteneceAlRango(regla, dias))
                .findFirst()
                .orElseThrow(() -> new BusinessValidationException(
                        "No existe una regla para los dias de reserva calculados"));
    }

    private boolean perteneceAlRango(
            ReglaSemaforo regla, BigDecimal dias) {

        boolean cumpleMinimo =
                dias.compareTo(regla.getDiasMin()) >= 0;

        boolean cumpleMaximo =
                regla.getDiasMax() == null
                        || dias.compareTo(regla.getDiasMax()) <= 0;

        return cumpleMinimo && cumpleMaximo;
    }

    @Override
    public List<SemaforoResumenDto> obtenerEstadoActualEmbalses() {
        throw new UnsupportedOperationException(TODO_MSG);
    }

    @Override
    public List<ReglaSemaforo> listarReglas() {
        throw new UnsupportedOperationException(TODO_MSG);
    }

    @Override
    public ReglaSemaforo actualizarRegla(Integer reglaId, ReglaSemaforoRequest request) {
        throw new UnsupportedOperationException(TODO_MSG);
    }
}
