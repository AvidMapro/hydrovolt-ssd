package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.embalse.ConfiguracionClimaticaDto;
import ec.edu.uce.hydrovolt.dto.embalse.ReglaSemaforoRequest;
import ec.edu.uce.hydrovolt.dto.embalse.ResultadoMotorSemaforoDto;
import ec.edu.uce.hydrovolt.dto.embalse.SemaforoResumenDto;
import ec.edu.uce.hydrovolt.exception.BusinessValidationException;
import ec.edu.uce.hydrovolt.model.Embalse;
import ec.edu.uce.hydrovolt.model.LecturaClimatica;
import ec.edu.uce.hydrovolt.model.LecturaEmbalse;
import ec.edu.uce.hydrovolt.model.ReglaSemaforo;
import ec.edu.uce.hydrovolt.model.enums.ColorSemaforo;
import ec.edu.uce.hydrovolt.model.enums.EstadoVigencia;
import ec.edu.uce.hydrovolt.model.enums.OrigenClimatico;
import ec.edu.uce.hydrovolt.repository.EmbalseRepository;
import ec.edu.uce.hydrovolt.repository.LecturaClimaticaRepository;
import ec.edu.uce.hydrovolt.repository.LecturaEmbalseRepository;
import ec.edu.uce.hydrovolt.repository.ReglaSemaforoRepository;
import ec.edu.uce.hydrovolt.service.ConfiguracionClimaticaService;
import ec.edu.uce.hydrovolt.service.SemaforoService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
public class SemaforoServiceImpl implements SemaforoService {

    private static final BigDecimal PASO = new BigDecimal("0.01");
    private static final BigDecimal LIMITE_DIAS = new BigDecimal("999.99");

    private static final ZoneId ZONA_HORARIA =
            ZoneId.of("America/Guayaquil");

    private final ReglaSemaforoRepository reglaSemaforoRepository;
    private final EmbalseRepository embalseRepository;
    private final LecturaEmbalseRepository lecturaEmbalseRepository;
    private final LecturaClimaticaRepository lecturaClimaticaRepository;
    private final ConfiguracionClimaticaService configuracionClimaticaService;
    private final MotorSemaforo motorSemaforo;

    public SemaforoServiceImpl(
            ReglaSemaforoRepository reglaSemaforoRepository,
            EmbalseRepository embalseRepository,
            LecturaEmbalseRepository lecturaEmbalseRepository,
            LecturaClimaticaRepository lecturaClimaticaRepository,
            ConfiguracionClimaticaService configuracionClimaticaService,
            MotorSemaforo motorSemaforo) {

        this.reglaSemaforoRepository = reglaSemaforoRepository;
        this.embalseRepository = embalseRepository;
        this.lecturaEmbalseRepository = lecturaEmbalseRepository;
        this.lecturaClimaticaRepository = lecturaClimaticaRepository;
        this.configuracionClimaticaService = configuracionClimaticaService;
        this.motorSemaforo = motorSemaforo;
    }

    @Override
    @Transactional(readOnly = true)
    public ReglaSemaforo clasificarPorDiasReserva(
            BigDecimal diasReserva) {

        if (diasReserva == null || diasReserva.signum() < 0) {
            throw new BusinessValidationException(
                    "Los dias de reserva deben ser mayores o iguales a cero");
        }

        return buscarRegla(
                diasReserva,
                reglaSemaforoRepository.findAllByOrderByDiasMinDesc());
    }

    private ReglaSemaforo buscarRegla(
            BigDecimal diasReserva,
            List<ReglaSemaforo> reglas) {

        BigDecimal dias = diasReserva.setScale(
                2, RoundingMode.HALF_UP);

        return reglas.stream()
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
    @Transactional(readOnly = true)
    public List<SemaforoResumenDto> obtenerEstadoActualEmbalses() {

        ConfiguracionClimaticaDto configuracion =
                configuracionClimaticaService.obtenerConfiguracion();

        LocalDateTime referencia =
                LocalDateTime.now(ZONA_HORARIA);

        List<ReglaSemaforo> reglas =
                reglaSemaforoRepository.findAllByOrderByDiasMinDesc();

        return embalseRepository.findAll().stream()
                .sorted(Comparator.comparing(Embalse::getNombre))
                .map(embalse -> construirResumen(
                        embalse, configuracion, referencia, reglas))
                .toList();
    }

    private SemaforoResumenDto construirResumen(
            Embalse embalse,
            ConfiguracionClimaticaDto configuracion,
            LocalDateTime referencia,
            List<ReglaSemaforo> reglas) {

        LecturaEmbalse hidraulica =
                lecturaEmbalseRepository
                        .findTopByEmbalseIdOrderByFechaDesc(
                                embalse.getId())
                        .orElse(null);

        LecturaClimatica clima =
                lecturaClimaticaRepository
                        .findTopByEmbalseIdOrderByFechaHoraDescIdDesc(
                                embalse.getId())
                        .orElse(null);

        ColorSemaforo colorBase = obtenerColorBase(
                hidraulica, configuracion, referencia, reglas);

        ResultadoMotorSemaforoDto resultado =
                motorSemaforo.evaluar(
                        hidraulica,
                        clima,
                        colorBase,
                        configuracion,
                        referencia);

        ReglaSemaforo reglaFinal = reglas.stream()
                .filter(regla ->
                        regla.getColor() == resultado.colorFinal())
                .findFirst()
                .orElse(null);

        boolean climaVigente =
                resultado.vigenciaClimatica()
                        == EstadoVigencia.VIGENTE;

        boolean hidraulicaVigente =
                resultado.vigenciaHidraulica()
                        == EstadoVigencia.VIGENTE;

        boolean mostrarHoras =
                hidraulicaVigente && reglaFinal != null;

        String estadoClimatico =
                obtenerEstadoClimatico(clima, resultado);

        return new SemaforoResumenDto(
                embalse.getId(),
                embalse.getNombre(),
                hidraulica == null ? null : hidraulica.getFecha(),
                hidraulica == null ? null : hidraulica.getCotaMsnm(),
                hidraulica == null ? null : hidraulica.getAguaUtilHm3(),
                hidraulica == null ? null : hidraulica.getPerdidaDiariaHm3(),
                hidraulica == null ? null : hidraulica.getDiasReserva(),
                climaVigente && clima != null
                        ? clima.getLluvia7dMm() : null,
                resultado.lluviaEstimada(),
                estadoClimatico,
                resultado.colorFinal(),
                mostrarHoras ? reglaFinal.getHorasCorteMin() : null,
                mostrarHoras ? reglaFinal.getHorasCorteMax() : null,
                resultado.mensaje());
    }

    private ColorSemaforo obtenerColorBase(
            LecturaEmbalse lectura,
            ConfiguracionClimaticaDto configuracion,
            LocalDateTime referencia,
            List<ReglaSemaforo> reglas) {

        if (lectura == null
                || lectura.getFecha() == null
                || lectura.getDiasReserva() == null
                || lectura.getDiasReserva().signum() < 0
                || lectura.getFecha().isAfter(referencia.toLocalDate())) {

            return null;
        }

        if (lectura.getFecha().isBefore(
                referencia.toLocalDate().minusDays(
                        configuracion.vigenciaHidraulicaDias()))) {

            return lectura.getColorSemaforo();
        }

        return buscarRegla(
                lectura.getDiasReserva(), reglas).getColor();
    }

    private String obtenerEstadoClimatico(
            LecturaClimatica clima,
            ResultadoMotorSemaforoDto resultado) {

        if (resultado.vigenciaClimatica() != EstadoVigencia.VIGENTE) {
            return resultado.vigenciaClimatica().name();
        }

        if (clima != null
                && clima.getOrigen() == OrigenClimatico.RESPALDO_HISTORICO) {

            return "ESTIMADO - " + resultado.nivelPrecipitacion().name();
        }

        return "EN VIVO - " + resultado.nivelPrecipitacion().name();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReglaSemaforo> listarReglas() {

        return reglaSemaforoRepository.findAllByOrderByDiasMinDesc();
    }

    @Override
    @Transactional
    public ReglaSemaforo actualizarRegla(
            Integer reglaId,
            ReglaSemaforoRequest request) {

        validarSolicitud(request);

        List<ReglaSemaforo> reglas =
                reglaSemaforoRepository.buscarReglasParaActualizar();

        ReglaSemaforo regla = reglas.stream()
                .filter(actual -> actual.getId().equals(reglaId))
                .findFirst()
                .orElseThrow(() -> new BusinessValidationException(
                        "La regla solicitada no existe"));

        if (regla.getColor() != request.color()) {
            throw new BusinessValidationException(
                    "No se permite cambiar el color de una regla");
        }

        Map<ColorSemaforo, ReglaSemaforo> porColor =
                new EnumMap<>(ColorSemaforo.class);

        reglas.forEach(actual ->
                porColor.put(actual.getColor(), actual));

        if (porColor.size() != ColorSemaforo.values().length
                || reglas.size() != ColorSemaforo.values().length) {

            throw new BusinessValidationException(
                    "La configuracion debe contener los cuatro colores");
        }

        regla.setDiasMin(request.diasMin().setScale(2));
        regla.setDiasMax(request.diasMax() == null
                ? null : request.diasMax().setScale(2));

        regla.setHorasCorteMin(request.horasCorteMin());
        regla.setHorasCorteMax(request.horasCorteMax());

        ajustarVecinas(regla, porColor);

        validarContinuidad(porColor);

        reglaSemaforoRepository.saveAll(reglas);

        return regla;
    }

    private void ajustarVecinas(
            ReglaSemaforo regla,
            Map<ColorSemaforo, ReglaSemaforo> reglas) {

        switch (regla.getColor()) {

            case VERDE -> reglas.get(ColorSemaforo.AMARILLO)
                    .setDiasMax(regla.getDiasMin().subtract(PASO));

            case AMARILLO -> {
                reglas.get(ColorSemaforo.VERDE)
                        .setDiasMin(regla.getDiasMax().add(PASO));

                reglas.get(ColorSemaforo.NARANJA)
                        .setDiasMax(regla.getDiasMin().subtract(PASO));
            }

            case NARANJA -> {
                reglas.get(ColorSemaforo.AMARILLO)
                        .setDiasMin(regla.getDiasMax().add(PASO));

                reglas.get(ColorSemaforo.ROJO)
                        .setDiasMax(regla.getDiasMin().subtract(PASO));
            }

            case ROJO -> reglas.get(ColorSemaforo.NARANJA)
                    .setDiasMin(regla.getDiasMax().add(PASO));
        }
    }

    private void validarSolicitud(ReglaSemaforoRequest request) {

        if (request == null
                || request.color() == null
                || request.diasMin() == null
                || request.horasCorteMin() == null
                || request.horasCorteMax() == null) {

            throw new BusinessValidationException(
                    "Los campos obligatorios deben estar completos");
        }

        validarDias(request.diasMin());

        if (request.diasMax() != null) {
            validarDias(request.diasMax());

            if (request.diasMax().compareTo(request.diasMin()) < 0) {
                throw new BusinessValidationException(
                        "El maximo de dias no puede ser menor al minimo");
            }
        }

        if ((request.color() == ColorSemaforo.VERDE)
                != (request.diasMax() == null)) {

            throw new BusinessValidationException(
                    "Solo la regla verde puede tener un maximo ilimitado");
        }

        if (request.color() == ColorSemaforo.ROJO
                && request.diasMin().signum() != 0) {

            throw new BusinessValidationException(
                    "La regla roja debe comenzar en cero dias");
        }

        if (request.horasCorteMin() < 0
                || request.horasCorteMax() > 24
                || request.horasCorteMax() < request.horasCorteMin()) {

            throw new BusinessValidationException(
                    "Las horas de corte deben formar un rango entre 0 y 24");
        }
    }

    private void validarDias(BigDecimal dias) {

        if (dias == null
                || dias.signum() < 0
                || dias.compareTo(LIMITE_DIAS) > 0
                || dias.stripTrailingZeros().scale() > 2) {

            throw new BusinessValidationException(
                    "Los dias deben estar entre 0 y 999.99 con hasta dos decimales");
        }
    }

    private void validarContinuidad(
            Map<ColorSemaforo, ReglaSemaforo> reglas) {

        List<ColorSemaforo> orden = List.of(
                ColorSemaforo.ROJO,
                ColorSemaforo.NARANJA,
                ColorSemaforo.AMARILLO,
                ColorSemaforo.VERDE);

        BigDecimal minimoEsperado = BigDecimal.ZERO;

        for (ColorSemaforo color : orden) {

            ReglaSemaforo regla = reglas.get(color);

            validarDias(regla.getDiasMin());

            if (regla.getDiasMin().compareTo(minimoEsperado) != 0) {
                throw new BusinessValidationException(
                        "Las reglas deben formar rangos continuos");
            }

            if (color == ColorSemaforo.VERDE) {

                if (regla.getDiasMax() != null) {
                    throw new BusinessValidationException(
                            "La regla verde debe tener un maximo ilimitado");
                }

            } else {

                validarDias(regla.getDiasMax());

                if (regla.getDiasMax().compareTo(regla.getDiasMin()) < 0) {
                    throw new BusinessValidationException(
                            "El cambio genera un rango invalido en " + color);
                }

                minimoEsperado = regla.getDiasMax().add(PASO);
            }
        }
    }
}