package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.simulacion.AprobacionP2Request;
import ec.edu.uce.hydrovolt.dto.simulacion.AutonomiaDiagnosticoDto;
import ec.edu.uce.hydrovolt.dto.simulacion.PlanApagadoResumenDto;
import ec.edu.uce.hydrovolt.dto.simulacion.PlanAreaEstadoDto;
import ec.edu.uce.hydrovolt.dto.simulacion.SimulacionRequest;
import ec.edu.uce.hydrovolt.exception.BusinessValidationException;
import ec.edu.uce.hydrovolt.exception.ResourceNotFoundException;
import ec.edu.uce.hydrovolt.model.Area;
import ec.edu.uce.hydrovolt.model.PlanApagado;
import ec.edu.uce.hydrovolt.model.PlanArea;
import ec.edu.uce.hydrovolt.model.Planta;
import ec.edu.uce.hydrovolt.model.Usuario;
import ec.edu.uce.hydrovolt.model.enums.EstadoPlan;
import ec.edu.uce.hydrovolt.model.enums.PrioridadArea;
import ec.edu.uce.hydrovolt.model.enums.RolUsuario;
import ec.edu.uce.hydrovolt.repository.AreaRepository;
import ec.edu.uce.hydrovolt.repository.PlanApagadoRepository;
import ec.edu.uce.hydrovolt.repository.PlanAreaRepository;
import ec.edu.uce.hydrovolt.repository.PlantaRepository;
import ec.edu.uce.hydrovolt.repository.UsuarioRepository;
import ec.edu.uce.hydrovolt.service.AuditoriaService;
import ec.edu.uce.hydrovolt.service.AutonomiaService;
import ec.edu.uce.hydrovolt.service.DeslastreService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class DeslastreServiceImpl implements DeslastreService {

    private static final BigDecimal UMBRAL_REABASTECIMIENTO = new BigDecimal("0.20");
    private static final BigDecimal SESENTA = new BigDecimal("60");
    private static final int MIN_HORAS_CORTE = 1;
    private static final int MAX_HORAS_CORTE = 24;
    private static final String ENTIDAD_PLAN = "PlanApagado";

    private final PlantaRepository plantaRepository;
    private final AreaRepository areaRepository;
    private final UsuarioRepository usuarioRepository;
    private final PlanApagadoRepository planApagadoRepository;
    private final PlanAreaRepository planAreaRepository;
    private final AutonomiaService autonomiaService;
    private final AuditoriaService auditoriaService;

    public DeslastreServiceImpl(
            PlantaRepository plantaRepository,
            AreaRepository areaRepository,
            UsuarioRepository usuarioRepository,
            PlanApagadoRepository planApagadoRepository,
            PlanAreaRepository planAreaRepository,
            AutonomiaService autonomiaService,
            AuditoriaService auditoriaService) {
        this.plantaRepository = plantaRepository;
        this.areaRepository = areaRepository;
        this.usuarioRepository = usuarioRepository;
        this.planApagadoRepository = planApagadoRepository;
        this.planAreaRepository = planAreaRepository;
        this.autonomiaService = autonomiaService;
        this.auditoriaService = auditoriaService;
    }

    @Override
    @Transactional
    public PlanApagadoResumenDto simularPlanApagado(SimulacionRequest request, String username) {
        validarSolicitudSimulacion(request);
        Usuario usuario = buscarUsuarioAutorizado(username);
        Planta planta = buscarPlantaConEquipos(request.plantaId());
        List<Area> areasActivas = obtenerAreasActivas(planta.getId());

        BigDecimal consumoInicial = sumarConsumoAreas(areasActivas);
        AutonomiaDiagnosticoDto diagnosticoInicial =
                autonomiaService.diagnosticar(planta, consumoInicial, request.horasCorte());

        PlanApagado plan = construirPlanBase(planta, usuario, request, consumoInicial, diagnosticoInicial);
        List<PlanArea> planAreas = construirPlanAreasIniciales(plan, areasActivas);

        AutonomiaDiagnosticoDto diagnosticoFinal = ejecutarDeslastreEscalonado(
                plan, planta, planAreas, consumoInicial, diagnosticoInicial, request.horasCorte());

        actualizarMetricasPlan(plan, planta, diagnosticoFinal);
        PlanApagado guardado = planApagadoRepository.save(plan);
        planAreaRepository.saveAll(planAreas);

        auditoriaService.registrar(
                usuario.getId(),
                "SIMULAR_PLAN",
                ENTIDAD_PLAN,
                guardado.getId(),
                "Simulación de corte (" + request.horasCorte() + " h) con estado " + guardado.getEstado().name()
        );

        return construirResumen(guardado, planta, planAreas);
    }

    @Override
    @Transactional
    public PlanApagadoResumenDto aprobarAreasP2(AprobacionP2Request request, String username) {
        validarSolicitudAprobacionP2(request);
        Usuario usuario = buscarUsuarioAutorizado(username);
        PlanApagado plan = buscarPlan(request.planId());
        List<PlanArea> planAreas = planAreaRepository.findByPlanIdOrderByOrdenApagadoAsc(plan.getId());

        validarPlanConP2Pendientes(plan, planAreas);
        aplicarAprobacionP2(planAreas, request.areasP2AprobadasIds());

        Planta planta = buscarPlantaConEquipos(plan.getPlanta().getId());
        BigDecimal consumoActivo = sumarConsumoEncendido(planAreas);
        AutonomiaDiagnosticoDto diagnosticoFinal =
                autonomiaService.diagnosticar(planta, consumoActivo, plan.getHorasCorte());

        plan.setEstado(esSuficiente(diagnosticoFinal) ? EstadoPlan.CON_DESLASTRE : EstadoPlan.ALERTA_ROJA);
        actualizarMetricasPlan(plan, planta, diagnosticoFinal);

        PlanApagado guardado = planApagadoRepository.save(plan);
        planAreaRepository.saveAll(planAreas);

        auditoriaService.registrar(
                usuario.getId(),
                "APROBAR_P2",
                ENTIDAD_PLAN,
                guardado.getId(),
                "Aprobación de deslastre P2 (" + request.areasP2AprobadasIds().size()
                        + " áreas). Estado final: " + guardado.getEstado().name()
        );

        return construirResumen(guardado, planta, planAreas);
    }

    @Override
    @Transactional(readOnly = true)
    public PlanApagadoResumenDto obtenerResumenPlan(Long planId) {
        PlanApagado plan = buscarPlan(planId);
        Planta planta = buscarPlantaConEquipos(plan.getPlanta().getId());
        List<PlanArea> planAreas = planAreaRepository.findByPlanIdOrderByOrdenApagadoAsc(planId);
        return construirResumen(plan, planta, planAreas);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlanAreaEstadoDto> listarDetalleAreasPlan(Long planId) {
        buscarPlan(planId);
        return planAreaRepository.findByPlanIdOrderByOrdenApagadoAsc(planId).stream()
                .sorted(Comparator.comparing(PlanArea::getPrioridadAlSimular)
                        .thenComparing(pa -> pa.getArea().getNombre(), String.CASE_INSENSITIVE_ORDER))
                .map(this::construirDetalleArea)
                .toList();
    }

    private AutonomiaDiagnosticoDto ejecutarDeslastreEscalonado(
            PlanApagado plan,
            Planta planta,
            List<PlanArea> planAreas,
            BigDecimal consumoActual,
            AutonomiaDiagnosticoDto diagnosticoActual,
            int horasCorte) {
        if (esSuficiente(diagnosticoActual)) {
            plan.setEstado(EstadoPlan.SIN_APAGADO);
            return diagnosticoActual;
        }

        int[] siguienteOrden = {1};
        BigDecimal[] consumoRef = {consumoActual};
        AutonomiaDiagnosticoDto[] diagRef = {diagnosticoActual};

        if (deslastrarPrioridad(planta, planAreas, PrioridadArea.P4, horasCorte,
                consumoRef, diagRef, siguienteOrden)) {
            plan.setEstado(EstadoPlan.CON_DESLASTRE);
            return diagRef[0];
        }

        if (deslastrarPrioridad(planta, planAreas, PrioridadArea.P3, horasCorte,
                consumoRef, diagRef, siguienteOrden)) {
            plan.setEstado(EstadoPlan.CON_DESLASTRE);
            return diagRef[0];
        }

        evaluarPropuestaP2YAlerta(plan, planta, planAreas, consumoRef[0], horasCorte);
        return diagRef[0];
    }

    private boolean deslastrarPrioridad(
            Planta planta,
            List<PlanArea> planAreas,
            PrioridadArea prioridad,
            int horasCorte,
            BigDecimal[] consumoRef,
            AutonomiaDiagnosticoDto[] diagRef,
            int[] siguienteOrden) {
        List<PlanArea> candidatas = planAreas.stream()
                .filter(pa -> pa.getPrioridadAlSimular() == prioridad)
                .filter(pa -> !pa.getArea().isEsCadenaFrio())
                .sorted(ordenDeslastre())
                .toList();

        for (PlanArea candidata : candidatas) {
            asegurarProteccionP1(candidata);
            candidata.setApagada(true);
            candidata.setOrdenApagado(siguienteOrden[0]++);
            consumoRef[0] = normalizarEscala2(consumoRef[0].subtract(candidata.getConsumoKwAlSimular()));
            diagRef[0] = autonomiaService.diagnosticar(planta, consumoRef[0], horasCorte);
            if (esSuficiente(diagRef[0])) {
                return true;
            }
        }
        return false;
    }

    private void evaluarPropuestaP2YAlerta(
            PlanApagado plan,
            Planta planta,
            List<PlanArea> planAreas,
            BigDecimal consumoTrasP4P3,
            int horasCorte) {
        List<PlanArea> candidatasP2 = planAreas.stream()
                .filter(pa -> pa.getPrioridadAlSimular() == PrioridadArea.P2)
                .filter(pa -> !pa.getArea().isEsCadenaFrio())
                .sorted(ordenDeslastre())
                .toList();

        if (candidatasP2.isEmpty()) {
            plan.setEstado(EstadoPlan.ALERTA_ROJA);
            return;
        }

        BigDecimal consumoSoloP1 = sumarConsumoVitalP1(planAreas);
        AutonomiaDiagnosticoDto diagSoloP1 = autonomiaService.diagnosticar(planta, consumoSoloP1, horasCorte);
        marcarPropuestasP2(planta, candidatasP2, consumoTrasP4P3, horasCorte, esSuficiente(diagSoloP1));

        plan.setEstado(esSuficiente(diagSoloP1)
                ? EstadoPlan.PENDIENTE_APROBACION_P2
                : EstadoPlan.ALERTA_ROJA);
    }

    private void marcarPropuestasP2(
            Planta planta,
            List<PlanArea> candidatasP2,
            BigDecimal consumoBase,
            int horasCorte,
            boolean detenerAlAlcanzar) {
        BigDecimal consumoSimulado = consumoBase;
        for (PlanArea candidata : candidatasP2) {
            candidata.setRequiereAprobacion(true);
            candidata.setAprobada(null);
            candidata.setApagada(false);
            consumoSimulado = normalizarEscala2(consumoSimulado.subtract(candidata.getConsumoKwAlSimular()));
            if (detenerAlAlcanzar
                    && esSuficiente(autonomiaService.diagnosticar(planta, consumoSimulado, horasCorte))) {
                break;
            }
        }
    }

    private void aplicarAprobacionP2(List<PlanArea> planAreas, List<Integer> idsSolicitados) {
        Map<Integer, PlanArea> mapaPorAreaId = new HashMap<>();
        int maxOrden = 0;
        for (PlanArea pa : planAreas) {
            mapaPorAreaId.put(pa.getArea().getId(), pa);
            if (pa.getOrdenApagado() != null && pa.getOrdenApagado() > maxOrden) {
                maxOrden = pa.getOrdenApagado();
            }
        }

        Set<Integer> idsUnicos = new HashSet<>(idsSolicitados);
        for (Integer areaId : idsUnicos) {
            PlanArea objetivo = mapaPorAreaId.get(areaId);
            if (objetivo == null) {
                throw new BusinessValidationException(
                        "El área con ID " + areaId + " no pertenece al plan seleccionado.");
            }
            asegurarProteccionP1(objetivo);
            if (objetivo.getPrioridadAlSimular() != PrioridadArea.P2 || !objetivo.isRequiereAprobacion()) {
                throw new BusinessValidationException(
                        "Solo pueden aprobarse áreas P2 propuestas para deslastre en este plan.");
            }
        }

        List<PlanArea> ordenadas = idsUnicos.stream()
                .map(mapaPorAreaId::get)
                .sorted(ordenDeslastre())
                .toList();

        int orden = maxOrden + 1;
        for (PlanArea aprobada : ordenadas) {
            aprobada.setAprobada(true);
            aprobada.setApagada(true);
            aprobada.setOrdenApagado(orden++);
        }

        for (PlanArea pa : planAreas) {
            if (pa.isRequiereAprobacion() && pa.getAprobada() == null) {
                pa.setAprobada(false);
                pa.setApagada(false);
            }
        }
    }

    private void actualizarMetricasPlan(
            PlanApagado plan, Planta planta, AutonomiaDiagnosticoDto diagnostico) {
        plan.setAutonomiaFinalH(normalizarEscala2(diagnostico.autonomiaDieselHoras()));
        plan.setAutonomiaBateriaMin(diagnostico.autonomiaUpsMinutos().setScale(1, RoundingMode.HALF_UP));
        plan.setDieselRestanteGal(calcularDieselRestante(
                planta.getDieselActualGal(), diagnostico.consumoGalHora(), plan.getHorasCorte()));

        if (esSuficiente(diagnostico)) {
            plan.setHoraAgotamiento(null);
        } else {
            plan.setHoraAgotamiento(
                    calcularHoraAgotamiento(plan.getInicioCorte(), diagnostico.autonomiaDieselHoras()));
        }
    }

    private PlanApagado construirPlanBase(
            Planta planta,
            Usuario usuario,
            SimulacionRequest request,
            BigDecimal consumoInicial,
            AutonomiaDiagnosticoDto diagnosticoInicial) {
        PlanApagado plan = new PlanApagado();
        plan.setPlanta(planta);
        plan.setUsuario(usuario);
        plan.setFechaHora(LocalDateTime.now());
        plan.setInicioCorte(request.inicioCorte());
        plan.setHorasCorte(request.horasCorte());
        plan.setConsumoTotalKw(normalizarEscala2(consumoInicial));
        plan.setAutonomiaInicialH(normalizarEscala2(diagnosticoInicial.autonomiaDieselHoras()));
        plan.setAutonomiaFinalH(normalizarEscala2(diagnosticoInicial.autonomiaDieselHoras()));
        plan.setAutonomiaBateriaMin(diagnosticoInicial.autonomiaUpsMinutos().setScale(1, RoundingMode.HALF_UP));
        plan.setTarifaKwh(request.tarifaKwh().setScale(4, RoundingMode.HALF_UP));
        plan.setPrecioGalon(normalizarEscala2(request.precioGalon()));
        plan.setEstado(EstadoPlan.SIN_APAGADO);
        plan.setDieselRestanteGal(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        return plan;
    }

    private List<PlanArea> construirPlanAreasIniciales(PlanApagado plan, List<Area> areasActivas) {
        return areasActivas.stream().map(area -> {
            PlanArea pa = new PlanArea();
            pa.setPlan(plan);
            pa.setArea(area);
            pa.setPrioridadAlSimular(area.getPrioridad());
            pa.setConsumoKwAlSimular(normalizarEscala2(area.getConsumoKw()));
            pa.setApagada(false);
            pa.setOrdenApagado(null);
            pa.setRequiereAprobacion(false);
            pa.setAprobada(null);
            return pa;
        }).toList();
    }

    private PlanApagadoResumenDto construirResumen(
            PlanApagado plan, Planta planta, List<PlanArea> planAreas) {
        List<String> areasApagadas = planAreas.stream()
                .filter(PlanArea::isApagada)
                .sorted(Comparator.comparing(
                        PlanArea::getOrdenApagado, Comparator.nullsLast(Integer::compareTo)))
                .map(pa -> pa.getArea().getNombre())
                .toList();

        return new PlanApagadoResumenDto(
                plan.getId(),
                planta.getId(),
                planta.getNombre(),
                plan.getFechaHora(),
                plan.getInicioCorte(),
                plan.getHorasCorte(),
                plan.getAutonomiaInicialH(),
                plan.getAutonomiaFinalH(),
                plan.getAutonomiaBateriaMin(),
                plan.getEstado(),
                plan.getHoraAgotamiento(),
                plan.getDieselRestanteGal(),
                requiereReabastecimiento(planta, plan.getDieselRestanteGal()),
                areasApagadas
        );
    }

    private PlanAreaEstadoDto construirDetalleArea(PlanArea pa) {
        Area area = pa.getArea();
        return new PlanAreaEstadoDto(
                area.getId(),
                area.getNombre(),
                pa.getPrioridadAlSimular(),
                area.isEsCadenaFrio(),
                pa.getConsumoKwAlSimular(),
                pa.isApagada(),
                pa.getOrdenApagado(),
                pa.isRequiereAprobacion(),
                pa.getAprobada()
        );
    }

    private void validarSolicitudSimulacion(SimulacionRequest request) {
        if (request == null) {
            throw new BusinessValidationException("Los parámetros de simulación son obligatorios.");
        }
        if (request.plantaId() == null || request.plantaId() <= 0) {
            throw new BusinessValidationException("Debe seleccionar una planta válida.");
        }
        if (request.inicioCorte() == null) {
            throw new BusinessValidationException("La fecha y hora de inicio del corte son obligatorias.");
        }
        if (request.horasCorte() == null
                || request.horasCorte() < MIN_HORAS_CORTE
                || request.horasCorte() > MAX_HORAS_CORTE) {
            throw new BusinessValidationException("La duración del corte debe estar entre 1 y 24 horas.");
        }
        if (request.tarifaKwh() == null || request.tarifaKwh().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessValidationException("La tarifa eléctrica debe ser mayor que 0 USD/kWh.");
        }
        if (request.precioGalon() == null || request.precioGalon().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessValidationException("El precio del galón de diésel debe ser mayor que 0 USD.");
        }
    }

    private void validarSolicitudAprobacionP2(AprobacionP2Request request) {
        if (request == null || request.planId() == null || request.planId() <= 0) {
            throw new BusinessValidationException("El identificador del plan es obligatorio.");
        }
        if (!request.confirmarApagado()) {
            throw new BusinessValidationException(
                    "Debe confirmar explícitamente el apagado temporal de las áreas P2 seleccionadas.");
        }
        if (request.areasP2AprobadasIds() == null || request.areasP2AprobadasIds().isEmpty()) {
            throw new BusinessValidationException("Debe seleccionar al menos un área P2 para aprobar su apagado.");
        }
    }

    private void validarPlanConP2Pendientes(PlanApagado plan, List<PlanArea> planAreas) {
        boolean estadoValido = plan.getEstado() == EstadoPlan.PENDIENTE_APROBACION_P2
                || plan.getEstado() == EstadoPlan.ALERTA_ROJA;
        boolean tienePendientes = planAreas.stream()
                .anyMatch(pa -> pa.isRequiereAprobacion() && pa.getAprobada() == null);
        if (!estadoValido || !tienePendientes) {
            throw new BusinessValidationException("Este plan no tiene áreas P2 pendientes de aprobación.");
        }
    }

    private void asegurarProteccionP1(PlanArea planArea) {
        if (planArea.getPrioridadAlSimular() == PrioridadArea.P1 || planArea.getArea().isEsCadenaFrio()) {
            throw new BusinessValidationException(
                    "VIOLACIÓN RNF-03: No está permitido apagar áreas vitales P1 ni de cadena de frío.");
        }
    }

    private List<Area> obtenerAreasActivas(Integer plantaId) {
        List<Area> activas = areaRepository.findByPlantaIdOrderByPrioridadAscNombreAsc(plantaId).stream()
                .filter(Area::isActivo)
                .toList();
        boolean tieneP1 = activas.stream()
                .anyMatch(area -> area.getPrioridad() == PrioridadArea.P1 || area.isEsCadenaFrio());
        if (!tieneP1) {
            throw new BusinessValidationException(
                    "La planta debe contar con al menos un área vital P1 activa para simular el corte.");
        }
        return activas;
    }

    private Usuario buscarUsuarioAutorizado(String username) {
        if (username == null || username.isBlank()) {
            throw new BusinessValidationException("Usuario no autenticado.");
        }
        Usuario usuario = usuarioRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado: " + username));
        if (!usuario.isActivo()
                || (usuario.getRol() != RolUsuario.JEFE_PLANTA && usuario.getRol() != RolUsuario.ADMIN)) {
            throw new BusinessValidationException("Usuario sin permisos para ejecutar planes de deslastre.");
        }
        return usuario;
    }

    private Planta buscarPlantaConEquipos(Integer plantaId) {
        return plantaRepository.findWithEquiposById(plantaId)
                .orElseThrow(() -> new ResourceNotFoundException("Planta no encontrada con ID: " + plantaId));
    }

    private PlanApagado buscarPlan(Long planId) {
        if (planId == null || planId <= 0) {
            throw new BusinessValidationException("El identificador del plan no es válido.");
        }
        return planApagadoRepository.findById(planId)
                .orElseThrow(() -> new ResourceNotFoundException("Plan de apagado no encontrado con ID: " + planId));
    }

    private Comparator<PlanArea> ordenDeslastre() {
        return Comparator.comparing(PlanArea::getConsumoKwAlSimular).reversed()
                .thenComparing(pa -> pa.getArea().getNombre(), String.CASE_INSENSITIVE_ORDER);
    }

    private BigDecimal sumarConsumoAreas(List<Area> areas) {
        return normalizarEscala2(areas.stream()
                .map(Area::getConsumoKw)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    private BigDecimal sumarConsumoEncendido(List<PlanArea> planAreas) {
        return normalizarEscala2(planAreas.stream()
                .filter(pa -> !pa.isApagada())
                .map(PlanArea::getConsumoKwAlSimular)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    private BigDecimal sumarConsumoVitalP1(List<PlanArea> planAreas) {
        return normalizarEscala2(planAreas.stream()
                .filter(pa -> pa.getPrioridadAlSimular() == PrioridadArea.P1 || pa.getArea().isEsCadenaFrio())
                .map(PlanArea::getConsumoKwAlSimular)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    private BigDecimal calcularDieselRestante(
            BigDecimal dieselActualGal, BigDecimal consumoGalHora, int horasCorte) {
        BigDecimal consumido = consumoGalHora.multiply(BigDecimal.valueOf(horasCorte));
        BigDecimal restante = dieselActualGal.subtract(consumido);
        return restante.signum() < 0
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : normalizarEscala2(restante);
    }

    private LocalDateTime calcularHoraAgotamiento(LocalDateTime inicioCorte, BigDecimal autonomiaHoras) {
        long minutos = autonomiaHoras.multiply(SESENTA)
                .setScale(0, RoundingMode.HALF_UP)
                .longValue();
        return inicioCorte.plusMinutes(minutos);
    }

    private boolean requiereReabastecimiento(Planta planta, BigDecimal dieselRestante) {
        BigDecimal umbral = planta.getCapacidadTanqueGal().multiply(UMBRAL_REABASTECIMIENTO);
        return dieselRestante.compareTo(umbral) < 0;
    }

    private boolean esSuficiente(AutonomiaDiagnosticoDto diagnostico) {
        return diagnostico.alcanzaCorte() && !diagnostico.sobrecarga();
    }

    private BigDecimal normalizarEscala2(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_UP);
    }
}