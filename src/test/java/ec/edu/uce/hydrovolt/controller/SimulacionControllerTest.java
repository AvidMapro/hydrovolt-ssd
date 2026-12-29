package ec.edu.uce.hydrovolt.controller;

import ec.edu.uce.hydrovolt.dto.planta.PlantaResumenDto;
import ec.edu.uce.hydrovolt.dto.simulacion.AprobacionP2Request;
import ec.edu.uce.hydrovolt.dto.simulacion.PlanApagadoResumenDto;
import ec.edu.uce.hydrovolt.dto.simulacion.PlanAreaEstadoDto;
import ec.edu.uce.hydrovolt.dto.simulacion.SimulacionRequest;
import ec.edu.uce.hydrovolt.exception.BusinessValidationException;
import ec.edu.uce.hydrovolt.model.Planta;
import ec.edu.uce.hydrovolt.model.enums.EstadoPlan;
import ec.edu.uce.hydrovolt.model.enums.PrioridadArea;
import ec.edu.uce.hydrovolt.service.DeslastreService;
import ec.edu.uce.hydrovolt.service.HojaRutaCostosService;
import ec.edu.uce.hydrovolt.service.PlantaConfigService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SimulacionControllerTest {

    private static final LocalDateTime INICIO = LocalDateTime.of(2026, 12, 28, 8, 0);

    @Mock
    private DeslastreService deslastreService;
    @Mock
    private HojaRutaCostosService hojaRutaCostosService;
    @Mock
    private PlantaConfigService plantaConfigService;

    private SimulacionController controller;

    @BeforeEach
    void setUp() {
        controller = new SimulacionController(
                deslastreService, hojaRutaCostosService, plantaConfigService);
    }

    @Test
    void pantallaSimulacion_sinPlanId_cargaDatosPlanta() {
        prepararMockPlanta();
        Model model = new ExtendedModelMap();

        String vista = controller.pantallaSimulacion(null, model);

        assertEquals("simulacion/index", vista);
        assertNotNull(model.getAttribute("resumenPlanta"));
        assertNotNull(model.getAttribute("planta"));
        assertNotNull(model.getAttribute("areasPlanta"));
        assertNotNull(model.getAttribute("inicioCorteDefault"));
        assertNull(model.getAttribute("plan"));
    }

    @Test
    void pantallaSimulacion_conPlanIdYP2Pendiente_marcaHayP2PendientesTrue() {
        prepararMockPlanta();
        PlanApagadoResumenDto resumen = crearResumen(1L, EstadoPlan.PENDIENTE_APROBACION_P2);
        List<PlanAreaEstadoDto> areas = List.of(
                new PlanAreaEstadoDto(4, "Pasteurización", PrioridadArea.P2, false,
                        new BigDecimal("35.00"), false, null, true, null));

        when(deslastreService.obtenerResumenPlan(1L)).thenReturn(resumen);
        when(deslastreService.listarDetalleAreasPlan(1L)).thenReturn(areas);
        Model model = new ExtendedModelMap();

        String vista = controller.pantallaSimulacion(1L, model);

        assertEquals("simulacion/index", vista);
        assertEquals(resumen, model.getAttribute("plan"));
        assertEquals(areas, model.getAttribute("planAreas"));
        assertEquals(Boolean.TRUE, model.getAttribute("hayP2Pendientes"));
    }

    @Test
    void pantallaSimulacion_conPlanIdSinP2Pendiente_marcaHayP2PendientesFalse() {
        prepararMockPlanta();
        PlanApagadoResumenDto resumen = crearResumen(2L, EstadoPlan.CON_DESLASTRE);
        List<PlanAreaEstadoDto> areas = List.of(
                new PlanAreaEstadoDto(4, "Pasteurización", PrioridadArea.P2, false,
                        new BigDecimal("35.00"), true, 5, true, Boolean.TRUE),
                new PlanAreaEstadoDto(1, "Tanques", PrioridadArea.P1, true,
                        new BigDecimal("25.00"), false, null, false, null));

        when(deslastreService.obtenerResumenPlan(2L)).thenReturn(resumen);
        when(deslastreService.listarDetalleAreasPlan(2L)).thenReturn(areas);
        Model model = new ExtendedModelMap();

        controller.pantallaSimulacion(2L, model);

        assertEquals(Boolean.FALSE, model.getAttribute("hayP2Pendientes"));
    }

    @Test
    void ejecutarSimulacion_conErrorDeCampo_redirigeSinEjecutarServicio() {
        BindingResult bindingResult = mock(BindingResult.class);
        FieldError fieldError = new FieldError("simulacionRequest", "horasCorte", "inválido");
        when(bindingResult.hasErrors()).thenReturn(true);
        when(bindingResult.getFieldError()).thenReturn(fieldError);
        RedirectAttributesModelMap redirect = new RedirectAttributesModelMap();

        String vista = controller.ejecutarSimulacion(null, bindingResult, null, redirect);

        assertEquals("redirect:/simulacion", vista);
        assertTrue(String.valueOf(redirect.getFlashAttributes().get("mensajeError"))
                .contains("horasCorte"));
        verify(deslastreService, never()).simularPlanApagado(null, null);
    }

    @Test
    void ejecutarSimulacion_conErrorGlobal_muestraMensajeGenerico() {
        BindingResult bindingResult = mock(BindingResult.class);
        when(bindingResult.hasErrors()).thenReturn(true);
        when(bindingResult.getFieldError()).thenReturn(null);
        RedirectAttributesModelMap redirect = new RedirectAttributesModelMap();

        String vista = controller.ejecutarSimulacion(null, bindingResult, null, redirect);

        assertEquals("redirect:/simulacion", vista);
        assertNotNull(redirect.getFlashAttributes().get("mensajeError"));
    }

    @Test
    void ejecutarSimulacion_sinApagado_asignaMensajeExitoYPlanId() {
        verificarResultadoSimulacion(10L, EstadoPlan.SIN_APAGADO, "mensajeExito");
    }

    @Test
    void ejecutarSimulacion_conDeslastre_asignaMensajeExitoYPlanId() {
        verificarResultadoSimulacion(11L, EstadoPlan.CON_DESLASTRE, "mensajeExito");
    }

    @Test
    void ejecutarSimulacion_pendienteP2_asignaMensajeAdvertenciaYPlanId() {
        verificarResultadoSimulacion(12L, EstadoPlan.PENDIENTE_APROBACION_P2, "mensajeAdvertencia");
    }

    @Test
    void ejecutarSimulacion_alertaRoja_asignaMensajeErrorYPlanId() {
        verificarResultadoSimulacion(13L, EstadoPlan.ALERTA_ROJA, "mensajeError");
    }

    @Test
    void aprobarP2_conErrorYPlanId_redirigeConPlanId() {
        AprobacionP2Request req = new AprobacionP2Request(7L, List.of(), false);
        BindingResult bindingResult = mock(BindingResult.class);
        when(bindingResult.hasErrors()).thenReturn(true);
        RedirectAttributesModelMap redirect = new RedirectAttributesModelMap();

        String vista = controller.aprobarP2(req, bindingResult, null, redirect);

        assertEquals("redirect:/simulacion?planId=7", vista);
        assertNotNull(redirect.getFlashAttributes().get("mensajeError"));
    }

    @Test
    void aprobarP2_conErrorSinPlanId_redirigeBase() {
        AprobacionP2Request req = new AprobacionP2Request(null, List.of(), false);
        BindingResult bindingResult = mock(BindingResult.class);
        when(bindingResult.hasErrors()).thenReturn(true);
        RedirectAttributesModelMap redirect = new RedirectAttributesModelMap();

        String vista = controller.aprobarP2(req, bindingResult, null, redirect);

        assertEquals("redirect:/simulacion", vista);
        assertNotNull(redirect.getFlashAttributes().get("mensajeError"));
    }

    @Test
    void aprobarP2_valido_ejecutaServicioYRedirigeConPlanId() {
        AprobacionP2Request req = new AprobacionP2Request(5L, List.of(4), true);
        BindingResult bindingResult = mock(BindingResult.class);
        Authentication auth = mock(Authentication.class);
        when(bindingResult.hasErrors()).thenReturn(false);
        when(auth.getName()).thenReturn("jefe.planta");
        when(deslastreService.aprobarAreasP2(req, "jefe.planta"))
                .thenReturn(crearResumen(5L, EstadoPlan.CON_DESLASTRE));
        RedirectAttributesModelMap redirect = new RedirectAttributesModelMap();

        String vista = controller.aprobarP2(req, bindingResult, auth, redirect);

        assertEquals("redirect:/simulacion?planId=5", vista);
        assertNotNull(redirect.getFlashAttributes().get("mensajeExito"));
    }

    @Test
    void verHojaRuta_invocaServicioYRetornaVista() {
        Model model = new ExtendedModelMap();

        String vista = controller.verHojaRuta(3L, model);

        assertEquals("simulacion/hoja-ruta", vista);
        assertTrue(model.containsAttribute("hojaRuta"));
        verify(hojaRutaCostosService).generarHojaRuta(3L);
    }

    @Test
    void manejarExcepcionNegocio_guardaMensajeErrorYRedirige() {
        RedirectAttributesModelMap redirect = new RedirectAttributesModelMap();

        String vista = controller.manejarExcepcionNegocio(
                new BusinessValidationException("Error controlado"), redirect);

        assertEquals("redirect:/simulacion", vista);
        assertEquals("Error controlado", redirect.getFlashAttributes().get("mensajeError"));
        assertFalse(redirect.getFlashAttributes().containsKey("mensajeExito"));
    }

    private void verificarResultadoSimulacion(Long planId, EstadoPlan estado, String flashKey) {
        SimulacionRequest req = new SimulacionRequest(
                1, INICIO, 12, new BigDecimal("0.1100"), new BigDecimal("1.80"));
        BindingResult bindingResult = mock(BindingResult.class);
        Authentication auth = mock(Authentication.class);
        when(bindingResult.hasErrors()).thenReturn(false);
        when(auth.getName()).thenReturn("jefe.planta");
        when(deslastreService.simularPlanApagado(req, "jefe.planta"))
                .thenReturn(crearResumen(planId, estado));
        RedirectAttributesModelMap redirect = new RedirectAttributesModelMap();

        String vista = controller.ejecutarSimulacion(req, bindingResult, auth, redirect);

        assertEquals("redirect:/simulacion?planId=" + planId, vista);
        assertNotNull(redirect.getFlashAttributes().get(flashKey));
    }

    private void prepararMockPlanta() {
        Planta planta = new Planta();
        planta.setId(1);
        PlantaResumenDto resumenPlanta = mock(PlantaResumenDto.class);
        when(resumenPlanta.planta()).thenReturn(planta);
        when(plantaConfigService.obtenerResumenPlanta()).thenReturn(resumenPlanta);
        when(plantaConfigService.listarAreasPorPlanta(1)).thenReturn(List.of());
    }

    private PlanApagadoResumenDto crearResumen(Long planId, EstadoPlan estado) {
        return new PlanApagadoResumenDto(
                planId,
                1,
                "Planta Lácteos",
                INICIO,
                INICIO,
                12,
                new BigDecimal("9.17"),
                new BigDecimal("12.82"),
                new BigDecimal("4.6"),
                estado,
                null,
                new BigDecimal("7.68"),
                true,
                List.of("Oficinas")
        );
    }
}