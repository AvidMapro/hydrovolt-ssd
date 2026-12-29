package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.simulacion.AprobacionP2Request;
import ec.edu.uce.hydrovolt.dto.simulacion.PlanApagadoResumenDto;
import ec.edu.uce.hydrovolt.dto.simulacion.PlanAreaEstadoDto;
import ec.edu.uce.hydrovolt.dto.simulacion.SimulacionRequest;
import ec.edu.uce.hydrovolt.exception.BusinessValidationException;
import ec.edu.uce.hydrovolt.exception.ResourceNotFoundException;
import ec.edu.uce.hydrovolt.model.Area;
import ec.edu.uce.hydrovolt.model.Generador;
import ec.edu.uce.hydrovolt.model.PlanApagado;
import ec.edu.uce.hydrovolt.model.PlanArea;
import ec.edu.uce.hydrovolt.model.Planta;
import ec.edu.uce.hydrovolt.model.Ups;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeslastreServiceImplTest {

    private static final LocalDateTime INICIO_CORTE = LocalDateTime.of(2026, 12, 28, 8, 0);
    private static final String USERNAME_JEFE = "jefe.planta";

    @Mock
    private PlantaRepository plantaRepository;
    @Mock
    private AreaRepository areaRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private PlanApagadoRepository planApagadoRepository;
    @Mock
    private PlanAreaRepository planAreaRepository;
    @Mock
    private AuditoriaService auditoriaService;

    @Captor
    private ArgumentCaptor<List<PlanArea>> planAreasCaptor;

    private DeslastreServiceImpl deslastreService;
    private Planta planta;
    private Usuario jefe;
    private List<Area> areasBase;

    @BeforeEach
    void setUp() {
        AutonomiaService autonomiaService = new AutonomiaServiceImpl();
        deslastreService = new DeslastreServiceImpl(
                plantaRepository,
                areaRepository,
                usuarioRepository,
                planApagadoRepository,
                planAreaRepository,
                autonomiaService,
                auditoriaService
        );
        planta = crearPlantaBase(new BigDecimal("120.00"), new BigDecimal("250.00"));
        jefe = crearUsuarioJefe();
        areasBase = crearAreasBase(planta);
    }

    @Test
    void apendiceA_doceHoras_apagaP4YP3_conDeslastreYAlertaTanque() {
        prepararMocksSimulacion(planta, areasBase);
        SimulacionRequest request = new SimulacionRequest(
                1, INICIO_CORTE, 12, new BigDecimal("0.1100"), new BigDecimal("1.80"));

        PlanApagadoResumenDto resumen = deslastreService.simularPlanApagado(request, USERNAME_JEFE);

        assertEquals(EstadoPlan.CON_DESLASTRE, resumen.estado());
        assertEquals(new BigDecimal("9.17"), resumen.autonomiaInicialH());
        assertEquals(new BigDecimal("12.82"), resumen.autonomiaFinalH());
        assertEquals(new BigDecimal("4.6"), resumen.autonomiaBateriaMin());
        assertEquals(new BigDecimal("7.68"), resumen.dieselRestanteGal());
        assertTrue(resumen.alertaReabastecimiento());
        assertNull(resumen.horaAgotamiento());
        assertEquals(4, resumen.areasApagadas().size());

        verify(planAreaRepository).saveAll(planAreasCaptor.capture());
        List<PlanArea> guardadas = planAreasCaptor.getValue();
        verificarNingunaP1Apagada(guardadas);
        assertEquals(4, guardadas.stream().filter(PlanArea::isApagada).count());
        assertTrue(guardadas.stream()
                .filter(pa -> pa.getPrioridadAlSimular() == PrioridadArea.P2)
                .noneMatch(PlanArea::isApagada));
        verify(auditoriaService).registrar(eq(2), eq("SIMULAR_PLAN"), eq("PlanApagado"), eq(1L), anyString());
    }

    @Test
    void conDeslastreSoloP4_alcanzaSinTocarP3() {
        planta.setDieselActualGal(new BigDecimal("145.00"));
        prepararMocksSimulacion(planta, areasBase);
        SimulacionRequest request = new SimulacionRequest(
                1, INICIO_CORTE, 12, new BigDecimal("0.1100"), new BigDecimal("1.80"));

        PlanApagadoResumenDto resumen = deslastreService.simularPlanApagado(request, USERNAME_JEFE);

        assertEquals(EstadoPlan.CON_DESLASTRE, resumen.estado());
        assertEquals(2, resumen.areasApagadas().size());
    }

    @Test
    void sinApagado_dieselSuficiente_noApagaNingunArea() {
        planta.setDieselActualGal(new BigDecimal("250.00"));
        prepararMocksSimulacion(planta, areasBase);
        SimulacionRequest request = new SimulacionRequest(
                1, INICIO_CORTE, 8, new BigDecimal("0.1100"), new BigDecimal("1.80"));

        PlanApagadoResumenDto resumen = deslastreService.simularPlanApagado(request, USERNAME_JEFE);

        assertEquals(EstadoPlan.SIN_APAGADO, resumen.estado());
        assertEquals(new BigDecimal("19.10"), resumen.autonomiaInicialH());
        assertEquals(new BigDecimal("19.10"), resumen.autonomiaFinalH());
        assertEquals(new BigDecimal("145.28"), resumen.dieselRestanteGal());
        assertFalse(resumen.alertaReabastecimiento());
        assertTrue(resumen.areasApagadas().isEmpty());
    }

    @Test
    void pendienteAprobacionP2_proponeSoloP2NecesariasSinApagarlas() {
        planta.setDieselActualGal(new BigDecimal("85.00"));
        prepararMocksSimulacion(planta, areasBase);
        SimulacionRequest request = new SimulacionRequest(
                1, INICIO_CORTE, 12, new BigDecimal("0.1100"), new BigDecimal("1.80"));

        PlanApagadoResumenDto resumen = deslastreService.simularPlanApagado(request, USERNAME_JEFE);

        assertEquals(EstadoPlan.PENDIENTE_APROBACION_P2, resumen.estado());
        assertEquals(new BigDecimal("9.08"), resumen.autonomiaFinalH());
        assertEquals(new BigDecimal("0.00"), resumen.dieselRestanteGal());
        assertEquals(INICIO_CORTE.plusMinutes(545), resumen.horaAgotamiento());
        assertTrue(resumen.alertaReabastecimiento());

        verify(planAreaRepository).saveAll(planAreasCaptor.capture());
        List<PlanArea> guardadas = planAreasCaptor.getValue();
        verificarNingunaP1Apagada(guardadas);
        assertEquals(1, guardadas.stream().filter(PlanArea::isRequiereAprobacion).count());
        assertTrue(guardadas.stream()
                .filter(PlanArea::isRequiereAprobacion)
                .noneMatch(PlanArea::isApagada));
    }

    @Test
    void aprobarAreasP2_confirmado_recalculaAConDeslastreYProtegeP1() {
        planta.setDieselActualGal(new BigDecimal("85.00"));
        PlanApagado plan = crearPlanPendiente(planta, jefe, 12);
        List<PlanArea> planAreas = crearPlanAreasPendientes(plan, areasBase);

        when(usuarioRepository.findByUsername(USERNAME_JEFE)).thenReturn(Optional.of(jefe));
        when(planApagadoRepository.findById(1L)).thenReturn(Optional.of(plan));
        when(planAreaRepository.findByPlanIdOrderByOrdenApagadoAsc(1L)).thenReturn(planAreas);
        when(plantaRepository.findWithEquiposById(1)).thenReturn(Optional.of(planta));
        when(planApagadoRepository.save(any(PlanApagado.class))).thenAnswer(inv -> inv.getArgument(0));
        when(planAreaRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        AprobacionP2Request aprobacion = new AprobacionP2Request(1L, List.of(4), true);
        PlanApagadoResumenDto resumen = deslastreService.aprobarAreasP2(aprobacion, USERNAME_JEFE);

        assertEquals(EstadoPlan.CON_DESLASTRE, resumen.estado());
        assertEquals(new BigDecimal("12.82"), resumen.autonomiaFinalH());
        assertEquals(new BigDecimal("5.44"), resumen.dieselRestanteGal());
        assertTrue(resumen.alertaReabastecimiento());
        assertNull(resumen.horaAgotamiento());
        assertEquals(5, resumen.areasApagadas().size());
        verificarNingunaP1Apagada(planAreas);
        verify(auditoriaService).registrar(eq(2), eq("APROBAR_P2"), eq("PlanApagado"), eq(1L), anyString());
    }

    @Test
    void aprobarAreasP2_rechazaNoSeleccionadaYMantieneAlertaRojaSiNoAlcanza() {
        planta.setDieselActualGal(new BigDecimal("40.00"));
        PlanApagado plan = crearPlanPendiente(planta, jefe, 12);
        List<PlanArea> planAreas = crearPlanAreasPendientes(plan, areasBase);
        planAreas.stream()
                .filter(pa -> pa.getArea().getId().equals(5))
                .forEach(pa -> pa.setRequiereAprobacion(true));

        when(usuarioRepository.findByUsername(USERNAME_JEFE)).thenReturn(Optional.of(jefe));
        when(planApagadoRepository.findById(1L)).thenReturn(Optional.of(plan));
        when(planAreaRepository.findByPlanIdOrderByOrdenApagadoAsc(1L)).thenReturn(planAreas);
        when(plantaRepository.findWithEquiposById(1)).thenReturn(Optional.of(planta));
        when(planApagadoRepository.save(any(PlanApagado.class))).thenAnswer(inv -> inv.getArgument(0));
        when(planAreaRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        PlanApagadoResumenDto resumen = deslastreService.aprobarAreasP2(
                new AprobacionP2Request(1L, List.of(4), true), USERNAME_JEFE);

        assertEquals(EstadoPlan.ALERTA_ROJA, resumen.estado());
        assertNotNull(resumen.horaAgotamiento());
        PlanArea area5 = planAreas.stream()
                .filter(pa -> pa.getArea().getId().equals(5))
                .findFirst().orElseThrow();
        assertEquals(Boolean.FALSE, area5.getAprobada());
        assertFalse(area5.isApagada());
    }

    @Test
    void alertaRoja_dieselInsuficienteInclusoSoloP1_calculaAgotamientoYProtegeP1() {
        planta.setDieselActualGal(new BigDecimal("40.00"));
        prepararMocksSimulacion(planta, areasBase);
        SimulacionRequest request = new SimulacionRequest(
                1, INICIO_CORTE, 12, new BigDecimal("0.1100"), new BigDecimal("1.80"));

        PlanApagadoResumenDto resumen = deslastreService.simularPlanApagado(request, USERNAME_JEFE);

        assertEquals(EstadoPlan.ALERTA_ROJA, resumen.estado());
        assertEquals(new BigDecimal("4.27"), resumen.autonomiaFinalH());
        assertEquals(new BigDecimal("0.00"), resumen.dieselRestanteGal());
        assertNotNull(resumen.horaAgotamiento());
        assertEquals(INICIO_CORTE.plusMinutes(256), resumen.horaAgotamiento());
        assertTrue(resumen.alertaReabastecimiento());

        verify(planAreaRepository).saveAll(planAreasCaptor.capture());
        verificarNingunaP1Apagada(planAreasCaptor.getValue());
    }

    @Test
    void simularPlanApagado_sinAreasP2_marcaAlertaRoja() {
        planta.setDieselActualGal(new BigDecimal("40.00"));
        List<Area> sinP2 = areasBase.stream()
                .filter(a -> a.getPrioridad() != PrioridadArea.P2)
                .toList();
        prepararMocksSimulacion(planta, sinP2);
        SimulacionRequest request = new SimulacionRequest(
                1, INICIO_CORTE, 12, new BigDecimal("0.1100"), new BigDecimal("1.80"));

        PlanApagadoResumenDto resumen = deslastreService.simularPlanApagado(request, USERNAME_JEFE);

        assertEquals(EstadoPlan.ALERTA_ROJA, resumen.estado());
        verify(planAreaRepository).saveAll(planAreasCaptor.capture());
        verificarNingunaP1Apagada(planAreasCaptor.getValue());
    }

    @Test
    void obtenerResumenPlan_retornaDatosYSecuenciaApagado() {
        PlanApagado plan = crearPlanPendiente(planta, jefe, 12);
        List<PlanArea> planAreas = crearPlanAreasPendientes(plan, areasBase);
        when(planApagadoRepository.findById(1L)).thenReturn(Optional.of(plan));
        when(plantaRepository.findWithEquiposById(1)).thenReturn(Optional.of(planta));
        when(planAreaRepository.findByPlanIdOrderByOrdenApagadoAsc(1L)).thenReturn(planAreas);

        PlanApagadoResumenDto resumen = deslastreService.obtenerResumenPlan(1L);

        assertEquals(1L, resumen.planId());
        assertEquals(EstadoPlan.PENDIENTE_APROBACION_P2, resumen.estado());
        assertEquals(4, resumen.areasApagadas().size());
    }

    @Test
    void listarDetalleAreasPlan_retornaDtosOrdenadosPorPrioridad() {
        PlanApagado plan = crearPlanPendiente(planta, jefe, 12);
        List<PlanArea> planAreas = crearPlanAreasPendientes(plan, areasBase);
        when(planApagadoRepository.findById(1L)).thenReturn(Optional.of(plan));
        when(planAreaRepository.findByPlanIdOrderByOrdenApagadoAsc(1L)).thenReturn(planAreas);

        List<PlanAreaEstadoDto> detalle = deslastreService.listarDetalleAreasPlan(1L);

        assertEquals(9, detalle.size());
        assertEquals(PrioridadArea.P1, detalle.get(0).prioridad());
        assertTrue(detalle.get(0).esCadenaFrio());
        PlanAreaEstadoDto p2 = detalle.stream()
                .filter(d -> d.areaId().equals(4))
                .findFirst().orElseThrow();
        assertTrue(p2.requiereAprobacion());
        assertNull(p2.aprobada());
        assertFalse(p2.apagada());
    }

    @Test
    void aprobarAreasP2_intentoApagarP1OCadenaFrio_lanzaExcepcionRnf03() {
        PlanApagado plan = crearPlanPendiente(planta, jefe, 12);
        List<PlanArea> planAreas = crearPlanAreasPendientes(plan, areasBase);
        when(usuarioRepository.findByUsername(USERNAME_JEFE)).thenReturn(Optional.of(jefe));
        when(planApagadoRepository.findById(1L)).thenReturn(Optional.of(plan));
        when(planAreaRepository.findByPlanIdOrderByOrdenApagadoAsc(1L)).thenReturn(planAreas);

        AprobacionP2Request intentoIlegal = new AprobacionP2Request(1L, List.of(1), true);
        assertThrows(BusinessValidationException.class,
                () -> deslastreService.aprobarAreasP2(intentoIlegal, USERNAME_JEFE));

        verificarNingunaP1Apagada(planAreas);
        verify(planApagadoRepository, never()).save(any(PlanApagado.class));
    }

    @Test
    void aprobarAreasP2_areaNoPerteneceOEsP3OPlanNoPendiente_lanzaExcepcion() {
        PlanApagado plan = crearPlanPendiente(planta, jefe, 12);
        List<PlanArea> planAreas = crearPlanAreasPendientes(plan, areasBase);
        when(usuarioRepository.findByUsername(USERNAME_JEFE)).thenReturn(Optional.of(jefe));
        when(planApagadoRepository.findById(1L)).thenReturn(Optional.of(plan));
        when(planAreaRepository.findByPlanIdOrderByOrdenApagadoAsc(1L)).thenReturn(planAreas);

        assertThrows(BusinessValidationException.class,
                () -> deslastreService.aprobarAreasP2(new AprobacionP2Request(1L, List.of(999), true), USERNAME_JEFE));
        assertThrows(BusinessValidationException.class,
                () -> deslastreService.aprobarAreasP2(new AprobacionP2Request(1L, List.of(6), true), USERNAME_JEFE));

        plan.setEstado(EstadoPlan.CON_DESLASTRE);
        assertThrows(BusinessValidationException.class,
                () -> deslastreService.aprobarAreasP2(new AprobacionP2Request(1L, List.of(4), true), USERNAME_JEFE));
    }

    @Test
    void aprobarAreasP2_solicitudInvalida_lanzaExcepcion() {
        assertThrows(BusinessValidationException.class,
                () -> deslastreService.aprobarAreasP2(null, USERNAME_JEFE));
        assertThrows(BusinessValidationException.class,
                () -> deslastreService.aprobarAreasP2(new AprobacionP2Request(0L, List.of(4), true), USERNAME_JEFE));
        assertThrows(BusinessValidationException.class,
                () -> deslastreService.aprobarAreasP2(new AprobacionP2Request(1L, List.of(4), false), USERNAME_JEFE));
        assertThrows(BusinessValidationException.class,
                () -> deslastreService.aprobarAreasP2(new AprobacionP2Request(1L, List.of(), true), USERNAME_JEFE));
    }

    @Test
    void simularPlanApagado_ignoraAreasInactivas() {
        areasBase.get(7).setActivo(false);
        prepararMocksSimulacion(planta, areasBase);
        SimulacionRequest request = new SimulacionRequest(
                1, INICIO_CORTE, 12, new BigDecimal("0.1100"), new BigDecimal("1.80"));

        PlanApagadoResumenDto resumen = deslastreService.simularPlanApagado(request, USERNAME_JEFE);

        assertEquals(EstadoPlan.CON_DESLASTRE, resumen.estado());
        verify(planAreaRepository).saveAll(planAreasCaptor.capture());
        assertEquals(8, planAreasCaptor.getValue().size());
        verificarNingunaP1Apagada(planAreasCaptor.getValue());
    }

    @Test
    void simularPlanApagado_sobrecargaEnP1_marcaAlertaRojaYProtegeP1() {
        planta.getGenerador().setPotenciaKw(new BigDecimal("60.00"));
        planta.setDieselActualGal(new BigDecimal("250.00"));
        prepararMocksSimulacion(planta, areasBase);
        SimulacionRequest request = new SimulacionRequest(
                1, INICIO_CORTE, 8, new BigDecimal("0.1100"), new BigDecimal("1.80"));

        PlanApagadoResumenDto resumen = deslastreService.simularPlanApagado(request, USERNAME_JEFE);

        assertEquals(EstadoPlan.ALERTA_ROJA, resumen.estado());
        verify(planAreaRepository).saveAll(planAreasCaptor.capture());
        verificarNingunaP1Apagada(planAreasCaptor.getValue());
    }

    @Test
    void simularPlanApagado_parametrosInvalidos_lanzaExcepcion() {
        assertThrows(BusinessValidationException.class,
                () -> deslastreService.simularPlanApagado(null, USERNAME_JEFE));
        assertThrows(BusinessValidationException.class,
                () -> deslastreService.simularPlanApagado(
                        new SimulacionRequest(0, INICIO_CORTE, 8, new BigDecimal("0.1100"), new BigDecimal("1.80")),
                        USERNAME_JEFE));
        assertThrows(BusinessValidationException.class,
                () -> deslastreService.simularPlanApagado(
                        new SimulacionRequest(1, null, 8, new BigDecimal("0.1100"), new BigDecimal("1.80")),
                        USERNAME_JEFE));
        assertThrows(BusinessValidationException.class,
                () -> deslastreService.simularPlanApagado(
                        new SimulacionRequest(1, INICIO_CORTE, 25, new BigDecimal("0.1100"), new BigDecimal("1.80")),
                        USERNAME_JEFE));
        assertThrows(BusinessValidationException.class,
                () -> deslastreService.simularPlanApagado(
                        new SimulacionRequest(1, INICIO_CORTE, 8, BigDecimal.ZERO, new BigDecimal("1.80")),
                        USERNAME_JEFE));
        assertThrows(BusinessValidationException.class,
                () -> deslastreService.simularPlanApagado(
                        new SimulacionRequest(1, INICIO_CORTE, 8, new BigDecimal("0.1100"), BigDecimal.ZERO),
                        USERNAME_JEFE));
        assertThrows(BusinessValidationException.class,
                () -> deslastreService.simularPlanApagado(
                        new SimulacionRequest(1, INICIO_CORTE, 8, new BigDecimal("0.1100"), new BigDecimal("1.80")),
                        " "));
    }

    @Test
    void simularPlanApagado_sinAreaP1Activa_lanzaExcepcion() {
        List<Area> sinP1 = areasBase.stream()
                .filter(a -> a.getPrioridad() != PrioridadArea.P1)
                .toList();
        when(usuarioRepository.findByUsername(USERNAME_JEFE)).thenReturn(Optional.of(jefe));
        when(plantaRepository.findWithEquiposById(1)).thenReturn(Optional.of(planta));
        when(areaRepository.findByPlantaIdOrderByPrioridadAscNombreAsc(1)).thenReturn(sinP1);

        SimulacionRequest request = new SimulacionRequest(
                1, INICIO_CORTE, 8, new BigDecimal("0.1100"), new BigDecimal("1.80"));
        assertThrows(BusinessValidationException.class,
                () -> deslastreService.simularPlanApagado(request, USERNAME_JEFE));
    }

    @Test
    void simularPlanApagado_usuarioInvalidoOInactivo_lanzaExcepcion() {
        SimulacionRequest request = new SimulacionRequest(
                1, INICIO_CORTE, 8, new BigDecimal("0.1100"), new BigDecimal("1.80"));

        when(usuarioRepository.findByUsername("desconocido")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> deslastreService.simularPlanApagado(request, "desconocido"));

        jefe.setActivo(false);
        when(usuarioRepository.findByUsername(USERNAME_JEFE)).thenReturn(Optional.of(jefe));
        assertThrows(BusinessValidationException.class,
                () -> deslastreService.simularPlanApagado(request, USERNAME_JEFE));
    }

    @Test
    void simularPlanApagado_plantaInexistente_lanzaResourceNotFound() {
        when(usuarioRepository.findByUsername(USERNAME_JEFE)).thenReturn(Optional.of(jefe));
        when(plantaRepository.findWithEquiposById(99)).thenReturn(Optional.empty());
        SimulacionRequest request = new SimulacionRequest(
                99, INICIO_CORTE, 8, new BigDecimal("0.1100"), new BigDecimal("1.80"));

        assertThrows(ResourceNotFoundException.class,
                () -> deslastreService.simularPlanApagado(request, USERNAME_JEFE));
    }

    @Test
    void obtenerResumenPlan_planIdInvalidoOInexistente_lanzaExcepcion() {
        assertThrows(BusinessValidationException.class, () -> deslastreService.obtenerResumenPlan(null));
        assertThrows(BusinessValidationException.class, () -> deslastreService.obtenerResumenPlan(0L));

        when(planApagadoRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> deslastreService.obtenerResumenPlan(99L));
    }

    private void prepararMocksSimulacion(Planta plantaActiva, List<Area> areas) {
        when(usuarioRepository.findByUsername(USERNAME_JEFE)).thenReturn(Optional.of(jefe));
        when(plantaRepository.findWithEquiposById(1)).thenReturn(Optional.of(plantaActiva));
        when(areaRepository.findByPlantaIdOrderByPrioridadAscNombreAsc(1)).thenReturn(areas);
        when(planApagadoRepository.save(any(PlanApagado.class))).thenAnswer(inv -> {
            PlanApagado plan = inv.getArgument(0);
            plan.setId(1L);
            return plan;
        });
        when(planAreaRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));
    }

    private void verificarNingunaP1Apagada(List<PlanArea> planAreas) {
        boolean algunaP1Apagada = planAreas.stream()
                .filter(pa -> pa.getPrioridadAlSimular() == PrioridadArea.P1 || pa.getArea().isEsCadenaFrio())
                .anyMatch(PlanArea::isApagada);
        assertFalse(algunaP1Apagada, "RNF-03 violada: un área vital P1 o cadena de frío fue apagada.");
    }

    private Planta crearPlantaBase(BigDecimal dieselActual, BigDecimal potenciaGenerador) {
        Generador generador = new Generador();
        generador.setId(1);
        generador.setMarca("Caterpillar");
        generador.setModelo("C9");
        generador.setPotenciaKw(potenciaGenerador);
        generador.setConsumoGalKwh50(new BigDecimal("0.0780"));
        generador.setConsumoGalKwh75(new BigDecimal("0.0720"));
        generador.setConsumoGalKwh100(new BigDecimal("0.0700"));

        Ups ups = new Ups();
        ups.setId(1);
        ups.setMarca("APC");
        ups.setModelo("Smart-UPS SRT");
        ups.setCapacidadWh(new BigDecimal("10000.00"));
        ups.setEficiencia(new BigDecimal("0.92"));

        Planta p = new Planta();
        p.setId(1);
        p.setNombre("Planta Agroindustrial Lácteos del Pichincha S.A.");
        p.setRuc("1799999999001");
        p.setCapacidadTanqueGal(new BigDecimal("300.00"));
        p.setDieselActualGal(dieselActual);
        p.setGenerador(generador);
        p.setUps(ups);
        return p;
    }

    private Usuario crearUsuarioJefe() {
        Usuario u = new Usuario();
        u.setId(2);
        u.setUsername(USERNAME_JEFE);
        u.setRol(RolUsuario.JEFE_PLANTA);
        u.setActivo(true);
        return u;
    }

    private List<Area> crearAreasBase(Planta p) {
        List<Area> lista = new ArrayList<>();
        lista.add(crearArea(1, p, "Tanques de enfriamiento de leche cruda", "25.00", PrioridadArea.P1, true));
        lista.add(crearArea(2, p, "Cuartos fríos de leche y yogur", "30.00", PrioridadArea.P1, true));
        lista.add(crearArea(3, p, "Cámaras de frío y maduración de quesos y mantequilla", "15.00", PrioridadArea.P1, true));
        lista.add(crearArea(4, p, "Línea de pasteurización y homogeneización", "35.00", PrioridadArea.P2, false));
        lista.add(crearArea(5, p, "Envasado en marcha y laboratorio de control de calidad", "15.00", PrioridadArea.P2, false));
        lista.add(crearArea(6, p, "Sistema CIP de lavado de equipos", "20.00", PrioridadArea.P3, false));
        lista.add(crearArea(7, p, "Bombas auxiliares, compresores de aire y bodega de empaques", "20.00", PrioridadArea.P3, false));
        lista.add(crearArea(8, p, "Oficinas administrativas y comedor", "12.00", PrioridadArea.P4, false));
        lista.add(crearArea(9, p, "Iluminación exterior, parqueaderos y climatización administrativa", "8.00", PrioridadArea.P4, false));
        return lista;
    }

    private Area crearArea(
            Integer id, Planta p, String nombre, String kw, PrioridadArea prioridad, boolean frio) {
        Area a = new Area();
        a.setId(id);
        a.setPlanta(p);
        a.setNombre(nombre);
        a.setConsumoKw(new BigDecimal(kw));
        a.setPrioridad(prioridad);
        a.setEsCadenaFrio(frio);
        a.setActivo(true);
        return a;
    }

    private PlanApagado crearPlanPendiente(Planta p, Usuario u, int horas) {
        PlanApagado plan = new PlanApagado();
        plan.setId(1L);
        plan.setPlanta(p);
        plan.setUsuario(u);
        plan.setFechaHora(INICIO_CORTE.minusMinutes(10));
        plan.setInicioCorte(INICIO_CORTE);
        plan.setHorasCorte(horas);
        plan.setConsumoTotalKw(new BigDecimal("180.00"));
        plan.setAutonomiaInicialH(new BigDecimal("6.49"));
        plan.setAutonomiaFinalH(new BigDecimal("9.08"));
        plan.setAutonomiaBateriaMin(new BigDecimal("3.1"));
        plan.setEstado(EstadoPlan.PENDIENTE_APROBACION_P2);
        plan.setTarifaKwh(new BigDecimal("0.1100"));
        plan.setPrecioGalon(new BigDecimal("1.80"));
        plan.setDieselRestanteGal(BigDecimal.ZERO.setScale(2));
        return plan;
    }

    private List<PlanArea> crearPlanAreasPendientes(PlanApagado plan, List<Area> areas) {
        List<PlanArea> resultado = new ArrayList<>();
        for (Area area : areas) {
            PlanArea pa = new PlanArea();
            pa.setPlan(plan);
            pa.setArea(area);
            pa.setPrioridadAlSimular(area.getPrioridad());
            pa.setConsumoKwAlSimular(area.getConsumoKw());
            boolean esP4OP3 = area.getPrioridad() == PrioridadArea.P4 || area.getPrioridad() == PrioridadArea.P3;
            pa.setApagada(esP4OP3);
            pa.setOrdenApagado(asignarOrdenBase(area.getId()));
            pa.setRequiereAprobacion(area.getId().equals(4));
            pa.setAprobada(null);
            resultado.add(pa);
        }
        return resultado;
    }

    private Integer asignarOrdenBase(Integer areaId) {
        return switch (areaId) {
            case 8 -> 1;
            case 9 -> 2;
            case 7 -> 3;
            case 6 -> 4;
            default -> null;
        };
    }
}