package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.planta.AreaRequest;
import ec.edu.uce.hydrovolt.dto.planta.PlantaConfigRequest;
import ec.edu.uce.hydrovolt.dto.planta.PlantaResumenDto;
import ec.edu.uce.hydrovolt.exception.BusinessValidationException;
import ec.edu.uce.hydrovolt.exception.ResourceNotFoundException;
import ec.edu.uce.hydrovolt.model.Area;
import ec.edu.uce.hydrovolt.model.Generador;
import ec.edu.uce.hydrovolt.model.Planta;
import ec.edu.uce.hydrovolt.model.Ups;
import ec.edu.uce.hydrovolt.model.enums.PrioridadArea;
import ec.edu.uce.hydrovolt.repository.AreaRepository;
import ec.edu.uce.hydrovolt.repository.GeneradorRepository;
import ec.edu.uce.hydrovolt.repository.PlantaRepository;
import ec.edu.uce.hydrovolt.repository.UpsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlantaConfigServiceImplTest {

    @Mock
    private PlantaRepository plantaRepository;

    @Mock
    private AreaRepository areaRepository;

    @Mock
    private GeneradorRepository generadorRepository;

    @Mock
    private UpsRepository upsRepository;

    @InjectMocks
    private PlantaConfigServiceImpl service;

    private Generador generadorC9;
    private Ups upsApc;
    private Planta plantaBase;
    private Area areaP1;

    @BeforeEach
    void setUp() {
        generadorC9 = new Generador();
        generadorC9.setId(1);
        generadorC9.setMarca("Caterpillar");
        generadorC9.setModelo("C9");
        generadorC9.setPotenciaKw(new BigDecimal("250.00"));

        upsApc = new Ups();
        upsApc.setId(1);
        upsApc.setMarca("APC");
        upsApc.setModelo("Smart-UPS SRT");
        upsApc.setCapacidadWh(new BigDecimal("10000.00"));
        upsApc.setEficiencia(new BigDecimal("0.92"));

        plantaBase = new Planta();
        plantaBase.setId(1);
        plantaBase.setNombre("Planta Agroindustrial Lácteos del Pichincha S.A.");
        plantaBase.setRuc("1799999999001");
        plantaBase.setCapacidadTanqueGal(new BigDecimal("300.00"));
        plantaBase.setDieselActualGal(new BigDecimal("120.00"));
        plantaBase.setGenerador(generadorC9);
        plantaBase.setUps(upsApc);

        areaP1 = crearArea(1, "Tanques de enfriamiento de leche cruda", "70.00", PrioridadArea.P1, true, true);
    }

    @Test
    void obtenerPlantaPrincipalDevuelvePlantaSeed() {
        when(plantaRepository.findFirstByOrderByIdAsc()).thenReturn(Optional.of(plantaBase));

        Planta resultado = service.obtenerPlantaPrincipal();

        assertSame(plantaBase, resultado);
    }

    @Test
    void obtenerPlantaPrincipalSinPlantasLanzaNotFound() {
        when(plantaRepository.findFirstByOrderByIdAsc()).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.obtenerPlantaPrincipal());
    }

    @Test
    void obtenerResumenPlantaCalculaTotalesPorPrioridadSinSobrecargaP1() {
        Area areaP2 = crearArea(2, "Pasteurización", "50.00", PrioridadArea.P2, false, true);
        Area areaP3 = crearArea(3, "Sistema CIP", "40.00", PrioridadArea.P3, false, true);
        Area areaP4 = crearArea(4, "Oficinas", "20.00", PrioridadArea.P4, false, true);
        Area areaP1Inactiva = crearArea(5, "Cámara en mantenimiento", "200.00", PrioridadArea.P1, true, false);

        when(plantaRepository.findFirstByOrderByIdAsc()).thenReturn(Optional.of(plantaBase));
        when(areaRepository.findByPlantaIdOrderByPrioridadAscNombreAsc(1))
                .thenReturn(List.of(areaP1, areaP2, areaP3, areaP4, areaP1Inactiva));

        PlantaResumenDto resumen = service.obtenerResumenPlanta();

        assertEquals(new BigDecimal("70.00"), resumen.totalP1Kw());
        assertEquals(new BigDecimal("50.00"), resumen.totalP2Kw());
        assertEquals(new BigDecimal("40.00"), resumen.totalP3Kw());
        assertEquals(new BigDecimal("20.00"), resumen.totalP4Kw());
        assertEquals(new BigDecimal("180.00"), resumen.consumoTotalKw());
        assertEquals(new BigDecimal("250.00"), resumen.capacidadGeneradorKw());
        assertEquals(new BigDecimal("72.00"), resumen.porcentajeCarga());
        assertEquals(new BigDecimal("40.00"), resumen.porcentajeTanque());
        assertFalse(resumen.dieselBajo());
        assertFalse(resumen.sobrecargaTotal());
        assertFalse(resumen.alertaSobrecargaP1());
        assertNull(resumen.mensajeAlertaP1());
    }

    @Test
    void obtenerResumenPlantaActivaAlertaSobrecargaP1CuandoP1SuperaGenerador() {
        Area p1Adicional = crearArea(2, "Cuartos fríos ampliados", "210.00", PrioridadArea.P1, true, true);
        plantaBase.setDieselActualGal(new BigDecimal("45.00"));

        when(plantaRepository.findFirstByOrderByIdAsc()).thenReturn(Optional.of(plantaBase));
        when(areaRepository.findByPlantaIdOrderByPrioridadAscNombreAsc(1))
                .thenReturn(List.of(areaP1, p1Adicional));

        PlantaResumenDto resumen = service.obtenerResumenPlanta();

        assertEquals(new BigDecimal("280.00"), resumen.totalP1Kw());
        assertEquals(new BigDecimal("280.00"), resumen.consumoTotalKw());
        assertTrue(resumen.alertaSobrecargaP1());
        assertTrue(resumen.sobrecargaTotal());
        assertTrue(resumen.dieselBajo());
        assertNotNull(resumen.mensajeAlertaP1());
        assertTrue(resumen.mensajeAlertaP1().contains("280.00"));
        assertTrue(resumen.mensajeAlertaP1().contains("250.00"));
    }

    @Test
    void actualizarPlantaConDatosValidosYConUps() {
        PlantaConfigRequest request = new PlantaConfigRequest(
                "  Planta Agroindustrial Lácteos del Pichincha S.A.  ",
                "1799999999001",
                new BigDecimal("350"),
                new BigDecimal("150.5"),
                1,
                1);

        when(plantaRepository.findWithEquiposById(1)).thenReturn(Optional.of(plantaBase));
        when(plantaRepository.existsByNombreIgnoreCaseAndIdNot(
                "Planta Agroindustrial Lácteos del Pichincha S.A.", 1)).thenReturn(false);
        when(plantaRepository.existsByRucAndIdNot("1799999999001", 1)).thenReturn(false);
        when(generadorRepository.findById(1)).thenReturn(Optional.of(generadorC9));
        when(upsRepository.findById(1)).thenReturn(Optional.of(upsApc));
        when(areaRepository.findByPlantaIdAndPrioridadAndActivoTrue(1, PrioridadArea.P1))
                .thenReturn(List.of(areaP1));
        when(plantaRepository.save(any(Planta.class))).thenAnswer(inv -> inv.getArgument(0));

        Planta actualizada = service.actualizarPlanta(1, request);

        assertEquals(new BigDecimal("350.00"), actualizada.getCapacidadTanqueGal());
        assertEquals(new BigDecimal("150.50"), actualizada.getDieselActualGal());
        assertSame(upsApc, actualizada.getUps());
    }

    @Test
    void actualizarPlantaSinUpsLimpiaUps() {
        PlantaConfigRequest request = new PlantaConfigRequest(
                "Planta Agroindustrial Lácteos del Pichincha S.A.",
                "1799999999001",
                new BigDecimal("300.00"),
                new BigDecimal("120.00"),
                1,
                null);

        when(plantaRepository.findWithEquiposById(1)).thenReturn(Optional.of(plantaBase));
        when(generadorRepository.findById(1)).thenReturn(Optional.of(generadorC9));
        when(areaRepository.findByPlantaIdAndPrioridadAndActivoTrue(1, PrioridadArea.P1))
                .thenReturn(List.of(areaP1));
        when(plantaRepository.save(any(Planta.class))).thenAnswer(inv -> inv.getArgument(0));

        Planta actualizada = service.actualizarPlanta(1, request);

        assertNull(actualizada.getUps());
        verifyNoInteractions(upsRepository);
    }

    @ParameterizedTest
    @MethodSource("solicitudesPlantaInvalidas")
    void actualizarPlantaRechazaDatosInvalidos(Integer plantaId, PlantaConfigRequest request) {
        assertThrows(BusinessValidationException.class,
                () -> service.actualizarPlanta(plantaId, request));

        verify(plantaRepository, never()).save(any());
    }

    private static Stream<Arguments> solicitudesPlantaInvalidas() {
        PlantaConfigRequest valida = new PlantaConfigRequest(
                "Planta", "1799999999001", new BigDecimal("300"), new BigDecimal("120"), 1, 1);
        return Stream.of(
                Arguments.of(null, valida),
                Arguments.of(0, valida),
                Arguments.of(1, null),
                Arguments.of(1, new PlantaConfigRequest(
                        "   ", "1799999999001", new BigDecimal("300"), new BigDecimal("120"), 1, null)),
                Arguments.of(1, new PlantaConfigRequest(
                        "P".repeat(101), "1799999999001", new BigDecimal("300"), new BigDecimal("120"), 1, null)),
                Arguments.of(1, new PlantaConfigRequest(
                        "Planta", "17999", new BigDecimal("300"), new BigDecimal("120"), 1, null)),
                Arguments.of(1, new PlantaConfigRequest(
                        "Planta", null, new BigDecimal("300"), new BigDecimal("120"), 1, null)),
                Arguments.of(1, new PlantaConfigRequest(
                        "Planta", "1799999999001", BigDecimal.ZERO, BigDecimal.ZERO, 1, null)),
                Arguments.of(1, new PlantaConfigRequest(
                        "Planta", "1799999999001", new BigDecimal("300"), new BigDecimal("-1"), 1, null)),
                Arguments.of(1, new PlantaConfigRequest(
                        "Planta", "1799999999001", new BigDecimal("300"), new BigDecimal("350"), 1, null)),
                Arguments.of(1, new PlantaConfigRequest(
                        "Planta", "1799999999001", new BigDecimal("300"), new BigDecimal("120"), null, null)),
                Arguments.of(1, new PlantaConfigRequest(
                        "Planta", "1799999999001", new BigDecimal("300"), new BigDecimal("120"), 0, null))
        );
    }

    @Test
    void actualizarPlantaRechazaNombreYRucDuplicados() {
        PlantaConfigRequest request = new PlantaConfigRequest(
                "Planta Duplicada", "1799999999002",
                new BigDecimal("300.00"), new BigDecimal("100.00"), 1, null);

        when(plantaRepository.findWithEquiposById(1)).thenReturn(Optional.of(plantaBase));
        when(plantaRepository.existsByNombreIgnoreCaseAndIdNot("Planta Duplicada", 1)).thenReturn(true);

        assertThrows(BusinessValidationException.class,
                () -> service.actualizarPlanta(1, request));

        when(plantaRepository.existsByNombreIgnoreCaseAndIdNot("Planta Duplicada", 1)).thenReturn(false);
        when(plantaRepository.existsByRucAndIdNot("1799999999002", 1)).thenReturn(true);

        assertThrows(BusinessValidationException.class,
                () -> service.actualizarPlanta(1, request));
    }

    @Test
    void actualizarPlantaRechazaPlantaGeneradorOUpsInexistentes() {
        PlantaConfigRequest request = new PlantaConfigRequest(
                "Planta", "1799999999001",
                new BigDecimal("300.00"), new BigDecimal("100.00"), 99, 88);

        when(plantaRepository.findWithEquiposById(99)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.actualizarPlanta(99, request));

        when(plantaRepository.findWithEquiposById(1)).thenReturn(Optional.of(plantaBase));
        when(generadorRepository.findById(99)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.actualizarPlanta(1, request));

        when(generadorRepository.findById(99)).thenReturn(Optional.of(generadorC9));
        when(upsRepository.findById(88)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.actualizarPlanta(1, request));
    }

    @Test
    void actualizarPlantaRechazaGeneradorMenorACargaP1() {
        Generador pequeno = new Generador();
        pequeno.setId(2);
        pequeno.setMarca("Mini");
        pequeno.setModelo("50K");
        pequeno.setPotenciaKw(new BigDecimal("50.00"));

        PlantaConfigRequest request = new PlantaConfigRequest(
                "Planta", "1799999999001",
                new BigDecimal("300.00"), new BigDecimal("100.00"), 2, null);

        when(plantaRepository.findWithEquiposById(1)).thenReturn(Optional.of(plantaBase));
        when(generadorRepository.findById(2)).thenReturn(Optional.of(pequeno));
        when(areaRepository.findByPlantaIdAndPrioridadAndActivoTrue(1, PrioridadArea.P1))
                .thenReturn(List.of(areaP1));

        BusinessValidationException ex = assertThrows(BusinessValidationException.class,
                () -> service.actualizarPlanta(1, request));

        assertTrue(ex.getMessage().contains("Sobrecarga vital P1"));
    }

    @Test
    void listarAreasPorPlantaValidaIdYExistencia() {
        when(plantaRepository.existsById(1)).thenReturn(true);
        when(areaRepository.findByPlantaIdOrderByPrioridadAscNombreAsc(1)).thenReturn(List.of(areaP1));

        List<Area> resultado = service.listarAreasPorPlanta(1);
        assertEquals(1, resultado.size());

        assertThrows(BusinessValidationException.class, () -> service.listarAreasPorPlanta(null));
        assertThrows(BusinessValidationException.class, () -> service.listarAreasPorPlanta(0));

        when(plantaRepository.existsById(99)).thenReturn(false);
        assertThrows(ResourceNotFoundException.class, () -> service.listarAreasPorPlanta(99));
    }

    @Test
    void guardarAreaValidaP1YP4() {
        AreaRequest reqP1 = new AreaRequest(1, "  Nuevo cuarto frío  ", new BigDecimal("50"), PrioridadArea.P1, true);
        AreaRequest reqP4 = new AreaRequest(1, "Bodega externa", new BigDecimal("10"), PrioridadArea.P4, false);

        when(plantaRepository.findWithEquiposById(1)).thenReturn(Optional.of(plantaBase));
        when(areaRepository.findByPlantaIdAndPrioridadAndActivoTrue(1, PrioridadArea.P1))
                .thenReturn(List.of(areaP1));
        when(areaRepository.save(any(Area.class))).thenAnswer(inv -> inv.getArgument(0));

        Area creadaP1 = service.guardarArea(reqP1);
        Area creadaP4 = service.guardarArea(reqP4);

        assertEquals("Nuevo cuarto frío", creadaP1.getNombre());
        assertEquals(new BigDecimal("50.00"), creadaP1.getConsumoKw());
        assertTrue(creadaP1.isEsCadenaFrio());
        assertTrue(creadaP1.isActivo());
        assertFalse(creadaP4.isEsCadenaFrio());
    }

    @ParameterizedTest
    @EnumSource(value = PrioridadArea.class, names = {"P2", "P3", "P4"})
    void guardarAreaRechazaCadenaDeFrioFueraDeP1(PrioridadArea prioridadNoVital) {
        AreaRequest request = new AreaRequest(
                1, "Cámara fría mal clasificada", new BigDecimal("15.00"), prioridadNoVital, true);

        BusinessValidationException ex = assertThrows(BusinessValidationException.class,
                () -> service.guardarArea(request));

        assertTrue(ex.getMessage().contains("RNF-03"));
        verify(areaRepository, never()).save(any());
    }

    @ParameterizedTest
    @MethodSource("solicitudesAreaInvalidas")
    void guardarAreaRechazaDatosInvalidos(AreaRequest request) {
        assertThrows(BusinessValidationException.class, () -> service.guardarArea(request));
        verify(areaRepository, never()).save(any());
    }

    private static Stream<Arguments> solicitudesAreaInvalidas() {
        return Stream.of(
                Arguments.of((Object) null),
                Arguments.of(new AreaRequest(null, "Area", new BigDecimal("10"), PrioridadArea.P2, false)),
                Arguments.of(new AreaRequest(0, "Area", new BigDecimal("10"), PrioridadArea.P2, false)),
                Arguments.of(new AreaRequest(1, "   ", new BigDecimal("10"), PrioridadArea.P2, false)),
                Arguments.of(new AreaRequest(1, "A".repeat(101), new BigDecimal("10"), PrioridadArea.P2, false)),
                Arguments.of(new AreaRequest(1, "Area", null, PrioridadArea.P2, false)),
                Arguments.of(new AreaRequest(1, "Area", BigDecimal.ZERO, PrioridadArea.P2, false)),
                Arguments.of(new AreaRequest(1, "Area", new BigDecimal("-5"), PrioridadArea.P2, false)),
                Arguments.of(new AreaRequest(1, "Area", new BigDecimal("10"), null, false))
        );
    }

    @Test
    void guardarAreaRechazaDuplicadaYSobrecargaP1() {
        AreaRequest duplicada = new AreaRequest(1, "Tanques", new BigDecimal("20"), PrioridadArea.P2, false);
        when(plantaRepository.findWithEquiposById(1)).thenReturn(Optional.of(plantaBase));
        when(areaRepository.existsByPlantaIdAndNombreIgnoreCase(1, "Tanques")).thenReturn(true);

        assertThrows(BusinessValidationException.class, () -> service.guardarArea(duplicada));

        AreaRequest sobrecarga = new AreaRequest(1, "Túnel congelación", new BigDecimal("200"), PrioridadArea.P1, true);
        when(areaRepository.existsByPlantaIdAndNombreIgnoreCase(1, "Túnel congelación")).thenReturn(false);
        when(areaRepository.findByPlantaIdAndPrioridadAndActivoTrue(1, PrioridadArea.P1))
                .thenReturn(List.of(areaP1));

        assertThrows(BusinessValidationException.class, () -> service.guardarArea(sobrecarga));
    }

    @Test
    void actualizarAreaValidaYReglasDeDominio() {
        Area otraP1 = crearArea(2, "Cuartos fríos", "30.00", PrioridadArea.P1, true, true);
        AreaRequest cambioP1Valido = new AreaRequest(1, "Tanques renovados", new BigDecimal("80"), PrioridadArea.P1, true);

        when(areaRepository.findById(1)).thenReturn(Optional.of(areaP1));
        when(plantaRepository.findWithEquiposById(1)).thenReturn(Optional.of(plantaBase));
        when(areaRepository.existsByPlantaIdAndNombreIgnoreCaseAndIdNot(1, "Tanques renovados", 1)).thenReturn(false);
        when(areaRepository.findByPlantaIdAndPrioridadAndActivoTrue(1, PrioridadArea.P1))
                .thenReturn(List.of(areaP1, otraP1));
        when(areaRepository.save(any(Area.class))).thenAnswer(inv -> inv.getArgument(0));

        Area actualizada = service.actualizarArea(1, cambioP1Valido);
        assertEquals("Tanques renovados", actualizada.getNombre());
        assertEquals(new BigDecimal("80.00"), actualizada.getConsumoKw());

        // Cambiar P1 a P2 cuando sí existe otra P1 activa es permitido (si esCadenaFrio=false)
        AreaRequest bajarAP2 = new AreaRequest(1, "Tanques renovados", new BigDecimal("20"), PrioridadArea.P2, false);
        when(areaRepository.countByPlantaIdAndPrioridadAndActivoTrueAndIdNot(1, PrioridadArea.P1, 1)).thenReturn(1L);
        Area rebajada = service.actualizarArea(1, bajarAP2);
        assertEquals(PrioridadArea.P2, rebajada.getPrioridad());
    }

    @Test
    void actualizarAreaRechazaErroresDeValidacionYUltimaP1Activa() {
        AreaRequest reqValida = new AreaRequest(1, "Area", new BigDecimal("20"), PrioridadArea.P2, false);
        assertThrows(BusinessValidationException.class, () -> service.actualizarArea(null, reqValida));
        assertThrows(BusinessValidationException.class, () -> service.actualizarArea(0, reqValida));

        when(areaRepository.findById(99)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.actualizarArea(99, reqValida));

        AreaRequest otraPlanta = new AreaRequest(2, "Area", new BigDecimal("20"), PrioridadArea.P2, false);
        when(areaRepository.findById(1)).thenReturn(Optional.of(areaP1));
        assertThrows(BusinessValidationException.class, () -> service.actualizarArea(1, otraPlanta));

        when(plantaRepository.findWithEquiposById(1)).thenReturn(Optional.of(plantaBase));
        when(areaRepository.existsByPlantaIdAndNombreIgnoreCaseAndIdNot(1, "Area", 1)).thenReturn(true);
        assertThrows(BusinessValidationException.class, () -> service.actualizarArea(1, reqValida));

        // Bajar la única P1 activa a P2 debe rechazarse
        when(areaRepository.existsByPlantaIdAndNombreIgnoreCaseAndIdNot(1, "Area", 1)).thenReturn(false);
        when(areaRepository.countByPlantaIdAndPrioridadAndActivoTrueAndIdNot(1, PrioridadArea.P1, 1)).thenReturn(0L);
        assertThrows(BusinessValidationException.class, () -> service.actualizarArea(1, reqValida));
    }

    @Test
    void cambiarEstadoAreaProtegeUltimaP1ActivaYControlaSobrecargaAlReactivar() {
        assertThrows(BusinessValidationException.class, () -> service.cambiarEstadoArea(null, false));
        assertThrows(BusinessValidationException.class, () -> service.cambiarEstadoArea(0, false));

        when(areaRepository.findById(99)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.cambiarEstadoArea(99, false));

        // Sin cambio de estado retorna sin guardar
        when(areaRepository.findById(1)).thenReturn(Optional.of(areaP1));
        assertSame(areaP1, service.cambiarEstadoArea(1, true));
        verify(areaRepository, never()).save(any());

        // Desactivar última área P1 activa debe bloquearse
        when(areaRepository.countByPlantaIdAndPrioridadAndActivoTrueAndIdNot(1, PrioridadArea.P1, 1)).thenReturn(0L);
        assertThrows(BusinessValidationException.class, () -> service.cambiarEstadoArea(1, false));

        // Desactivar P1 cuando existe otra P1 activa sí se permite
        when(areaRepository.countByPlantaIdAndPrioridadAndActivoTrueAndIdNot(1, PrioridadArea.P1, 1)).thenReturn(1L);
        when(areaRepository.save(any(Area.class))).thenAnswer(inv -> inv.getArgument(0));
        Area desactivada = service.cambiarEstadoArea(1, false);
        assertFalse(desactivada.isActivo());

        // Reactivar área P1 inactiva valida sobrecarga y activa si cabe en generador
        when(plantaRepository.findWithEquiposById(1)).thenReturn(Optional.of(plantaBase));
        when(areaRepository.findByPlantaIdAndPrioridadAndActivoTrue(1, PrioridadArea.P1))
                .thenReturn(List.of(crearArea(2, "Cuartos", "100.00", PrioridadArea.P1, true, true)));
        Area reactivada = service.cambiarEstadoArea(1, true);
        assertTrue(reactivada.isActivo());

        // Reactivar área P1 que excede generador debe rechazarse
        Area p1PesadaInactiva = crearArea(3, "Túnel", "200.00", PrioridadArea.P1, true, false);
        when(areaRepository.findById(3)).thenReturn(Optional.of(p1PesadaInactiva));
        assertThrows(BusinessValidationException.class, () -> service.cambiarEstadoArea(3, true));
    }

    @Test
    void eliminarAreaProtegeUltimaP1ActivaYReferenciasHistoricas() {
        assertThrows(BusinessValidationException.class, () -> service.eliminarArea(null));
        assertThrows(BusinessValidationException.class, () -> service.eliminarArea(0));

        when(areaRepository.findById(99)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.eliminarArea(99));

        // Última P1 activa no puede eliminarse
        when(areaRepository.findById(1)).thenReturn(Optional.of(areaP1));
        when(areaRepository.countByPlantaIdAndPrioridadAndActivoTrueAndIdNot(1, PrioridadArea.P1, 1)).thenReturn(0L);
        assertThrows(BusinessValidationException.class, () -> service.eliminarArea(1));

        // P1 con otra P1 activa existente sí puede eliminarse
        when(areaRepository.countByPlantaIdAndPrioridadAndActivoTrueAndIdNot(1, PrioridadArea.P1, 1)).thenReturn(2L);
        service.eliminarArea(1);
        verify(areaRepository).delete(areaP1);
        verify(areaRepository).flush();

        // Área P4 con referencias históricas dispara BusinessValidationException
        Area areaP4 = crearArea(8, "Oficinas", "12.00", PrioridadArea.P4, false, true);
        when(areaRepository.findById(8)).thenReturn(Optional.of(areaP4));
        doThrow(new DataIntegrityViolationException("FK")).when(areaRepository).flush();
        assertThrows(BusinessValidationException.class, () -> service.eliminarArea(8));
    }

    private Area crearArea(
            Integer id, String nombre, String consumo, PrioridadArea prioridad,
            boolean esCadenaFrio, boolean activo) {
        Area area = new Area();
        area.setId(id);
        area.setPlanta(plantaBase);
        area.setNombre(nombre);
        area.setConsumoKw(new BigDecimal(consumo));
        area.setPrioridad(prioridad);
        area.setEsCadenaFrio(esCadenaFrio);
        area.setActivo(activo);
        return area;
    }
}
