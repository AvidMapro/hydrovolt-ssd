package ec.edu.uce.hydrovolt.controller;

import ec.edu.uce.hydrovolt.dto.planta.PlantaResumenDto;
import ec.edu.uce.hydrovolt.dto.simulacion.AprobacionP2Request;
import ec.edu.uce.hydrovolt.dto.simulacion.PlanApagadoResumenDto;
import ec.edu.uce.hydrovolt.dto.simulacion.PlanAreaEstadoDto;
import ec.edu.uce.hydrovolt.dto.simulacion.SimulacionRequest;
import ec.edu.uce.hydrovolt.exception.BusinessValidationException;
import ec.edu.uce.hydrovolt.exception.ResourceNotFoundException;
import ec.edu.uce.hydrovolt.service.DeslastreService;
import ec.edu.uce.hydrovolt.service.HojaRutaCostosService;
import ec.edu.uce.hydrovolt.service.PlantaConfigService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Controller
@RequestMapping("/simulacion")
public class SimulacionController {

    private static final String REDIRECT_SIMULACION = "redirect:/simulacion";
    private static final String ATTR_EXITO = "mensajeExito";
    private static final String ATTR_ERROR = "mensajeError";
    private static final String ATTR_ADVERTENCIA = "mensajeAdvertencia";

    private final DeslastreService deslastreService;
    private final HojaRutaCostosService hojaRutaCostosService;
    private final PlantaConfigService plantaConfigService;

    public SimulacionController(
            DeslastreService deslastreService,
            HojaRutaCostosService hojaRutaCostosService,
            PlantaConfigService plantaConfigService) {
        this.deslastreService = deslastreService;
        this.hojaRutaCostosService = hojaRutaCostosService;
        this.plantaConfigService = plantaConfigService;
    }

    @GetMapping
    public String pantallaSimulacion(
            @RequestParam(required = false) Long planId,
            Model model) {
        PlantaResumenDto resumenPlanta = plantaConfigService.obtenerResumenPlanta();
        Integer plantaId = resumenPlanta.planta().getId();

        model.addAttribute("resumenPlanta", resumenPlanta);
        model.addAttribute("planta", resumenPlanta.planta());
        model.addAttribute("areasPlanta", plantaConfigService.listarAreasPorPlanta(plantaId));
        model.addAttribute("inicioCorteDefault", LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES));

        if (planId != null) {
            PlanApagadoResumenDto plan = deslastreService.obtenerResumenPlan(planId);
            List<PlanAreaEstadoDto> planAreas = deslastreService.listarDetalleAreasPlan(planId);
            boolean hayP2Pendientes = planAreas.stream()
                    .anyMatch(pa -> pa.requiereAprobacion() && pa.aprobada() == null);
            model.addAttribute("plan", plan);
            model.addAttribute("planAreas", planAreas);
            model.addAttribute("hayP2Pendientes", hayP2Pendientes);
        }

        return "simulacion/index";
    }

    @PostMapping
    public String ejecutarSimulacion(
            @Valid SimulacionRequest request,
            BindingResult bindingResult,
            Authentication auth,
            RedirectAttributes redirectAttributes) {
        if (tieneErroresValidacion(bindingResult, redirectAttributes)) {
            return REDIRECT_SIMULACION;
        }

        PlanApagadoResumenDto plan = deslastreService.simularPlanApagado(request, auth.getName());
        asignarMensajeResultado(plan, redirectAttributes);
        redirectAttributes.addAttribute("planId", plan.planId());
        return REDIRECT_SIMULACION;
    }

    @PostMapping("/aprobar-p2")
    public String aprobarP2(
            @Valid AprobacionP2Request request,
            BindingResult bindingResult,
            Authentication auth,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute(
                    ATTR_ERROR, "Seleccione al menos un área P2 y confirme explícitamente el apagado.");
            if (request != null && request.planId() != null) {
                redirectAttributes.addAttribute("planId", request.planId());
            }
            return REDIRECT_SIMULACION;
        }

        PlanApagadoResumenDto plan = deslastreService.aprobarAreasP2(request, auth.getName());
        asignarMensajeResultado(plan, redirectAttributes);
        redirectAttributes.addAttribute("planId", plan.planId());
        return REDIRECT_SIMULACION;
    }

    @GetMapping("/{planId}/hoja-ruta")
    public String verHojaRuta(@PathVariable Long planId, Model model) {
        model.addAttribute("hojaRuta", hojaRutaCostosService.generarHojaRuta(planId));
        return "simulacion/hoja-ruta";
    }

    @ExceptionHandler({BusinessValidationException.class, ResourceNotFoundException.class})
    public String manejarExcepcionNegocio(RuntimeException ex, RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute(ATTR_ERROR, ex.getMessage());
        return REDIRECT_SIMULACION;
    }

    private void asignarMensajeResultado(
            PlanApagadoResumenDto plan, RedirectAttributes redirectAttributes) {
        switch (plan.estado()) {
            case SIN_APAGADO -> redirectAttributes.addFlashAttribute(
                    ATTR_EXITO, "El respaldo cubre el corte completo sin necesidad de apagar áreas.");
            case CON_DESLASTRE -> redirectAttributes.addFlashAttribute(
                    ATTR_EXITO, "Plan generado con deslastre seguro. Áreas vitales P1 protegidas al 100 %.");
            case PENDIENTE_APROBACION_P2 -> redirectAttributes.addFlashAttribute(
                    ATTR_ADVERTENCIA,
                    "Se requiere la aprobación explícita del Jefe de Planta para apagar áreas críticas P2.");
            case ALERTA_ROJA -> redirectAttributes.addFlashAttribute(
                    ATTR_ERROR,
                    "ALERTA ROJA: la autonomía no alcanza las horas de corte incluso protegiendo solo P1.");
        }
    }

    private boolean tieneErroresValidacion(
            BindingResult bindingResult, RedirectAttributes redirectAttributes) {
        if (!bindingResult.hasErrors()) {
            return false;
        }
        FieldError fieldError = bindingResult.getFieldError();
        String detalle = fieldError != null
                ? "Dato inválido en '" + fieldError.getField() + "': verifique los rangos permitidos."
                : "Datos inválidos. Verifique duración (1–24 h), fecha, tarifa y precio del galón.";
        redirectAttributes.addFlashAttribute(ATTR_ERROR, detalle);
        return true;
    }
}