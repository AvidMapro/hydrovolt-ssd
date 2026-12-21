package ec.edu.uce.hydrovolt.controller;

import ec.edu.uce.hydrovolt.dto.planta.AreaRequest;
import ec.edu.uce.hydrovolt.dto.planta.PlantaConfigRequest;
import ec.edu.uce.hydrovolt.exception.BusinessValidationException;
import ec.edu.uce.hydrovolt.exception.ResourceNotFoundException;
import ec.edu.uce.hydrovolt.model.Area;
import ec.edu.uce.hydrovolt.model.Planta;
import ec.edu.uce.hydrovolt.model.enums.PrioridadArea;
import ec.edu.uce.hydrovolt.service.CatalogoEquiposService;
import ec.edu.uce.hydrovolt.service.PlantaConfigService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Controller
@RequestMapping("/planta")
public class PlantaController {

    private static final String REDIRECT_PLANTA = "redirect:/planta";
    private static final String ATTR_EXITO = "mensajeExito";
    private static final String ATTR_ERROR = "mensajeError";
    private static final BigDecimal CIEN = new BigDecimal("100");
    private static final BigDecimal UMBRAL_DIESEL_BAJO = new BigDecimal("20.00");

    private final PlantaConfigService plantaConfigService;
    private final CatalogoEquiposService catalogoEquiposService;

    public PlantaController(
            PlantaConfigService plantaConfigService,
            CatalogoEquiposService catalogoEquiposService) {
        this.plantaConfigService = plantaConfigService;
        this.catalogoEquiposService = catalogoEquiposService;
    }

    @GetMapping
    public String verConfiguracion(Model model) {
        Planta planta = plantaConfigService.obtenerPlantaPrincipal();
        List<Area> areas = plantaConfigService.listarAreasPorPlanta(planta.getId());

        BigDecimal consumoTotalKw = sumarConsumo(areas, null);
        BigDecimal consumoP1Kw = sumarConsumo(areas, PrioridadArea.P1);
        BigDecimal potenciaGenerador = planta.getGenerador().getPotenciaKw();

        BigDecimal porcentajeCarga = calcularPorcentaje(consumoTotalKw, potenciaGenerador);
        BigDecimal porcentajeTanque = calcularPorcentaje(
                planta.getDieselActualGal(), planta.getCapacidadTanqueGal());

        model.addAttribute("planta", planta);
        model.addAttribute("areas", areas);
        model.addAttribute("generadores", catalogoEquiposService.listarGeneradores());
        model.addAttribute("upsList", catalogoEquiposService.listarUps());
        model.addAttribute("prioridades", PrioridadArea.values());
        model.addAttribute("consumoTotalKw", consumoTotalKw);
        model.addAttribute("consumoP1Kw", consumoP1Kw);
        model.addAttribute("porcentajeCarga", porcentajeCarga);
        model.addAttribute("porcentajeTanque", porcentajeTanque);
        model.addAttribute("dieselBajo", porcentajeTanque.compareTo(UMBRAL_DIESEL_BAJO) < 0);
        model.addAttribute("sobrecargaTotal", consumoTotalKw.compareTo(potenciaGenerador) > 0);

        return "planta/index";
    }

    @PostMapping("/{id}")
    public String actualizarPlanta(
            @PathVariable Integer id,
            @Valid PlantaConfigRequest request,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (!tieneErroresValidacion(bindingResult, redirectAttributes)) {
            plantaConfigService.actualizarPlanta(id, request);
            redirectAttributes.addFlashAttribute(
                    ATTR_EXITO, "Configuración de planta actualizada correctamente.");
        }
        return REDIRECT_PLANTA;
    }

    @PostMapping("/areas")
    public String guardarArea(
            @Valid AreaRequest request,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (!tieneErroresValidacion(bindingResult, redirectAttributes)) {
            plantaConfigService.guardarArea(request);
            redirectAttributes.addFlashAttribute(
                    ATTR_EXITO, "Área registrada correctamente en la planta.");
        }
        return REDIRECT_PLANTA;
    }

    @PostMapping("/areas/{id}")
    public String actualizarArea(
            @PathVariable Integer id,
            @Valid AreaRequest request,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (!tieneErroresValidacion(bindingResult, redirectAttributes)) {
            plantaConfigService.actualizarArea(id, request);
            redirectAttributes.addFlashAttribute(
                    ATTR_EXITO, "Área actualizada correctamente.");
        }
        return REDIRECT_PLANTA;
    }

    @PostMapping("/areas/{id}/eliminar")
    public String eliminarArea(
            @PathVariable Integer id,
            RedirectAttributes redirectAttributes) {
        plantaConfigService.eliminarArea(id);
        redirectAttributes.addFlashAttribute(
                ATTR_EXITO, "Área eliminada correctamente.");
        return REDIRECT_PLANTA;
    }

    @ExceptionHandler({BusinessValidationException.class, ResourceNotFoundException.class})
    public String manejarExcepcionNegocio(
            RuntimeException ex,
            RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute(ATTR_ERROR, ex.getMessage());
        return REDIRECT_PLANTA;
    }

    private BigDecimal sumarConsumo(List<Area> areas, PrioridadArea prioridad) {
        return areas.stream()
                .filter(area -> prioridad == null || area.getPrioridad() == prioridad)
                .map(Area::getConsumoKw)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal calcularPorcentaje(BigDecimal parte, BigDecimal total) {
        if (total == null || total.signum() <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return parte.multiply(CIEN).divide(total, 2, RoundingMode.HALF_UP);
    }

    private boolean tieneErroresValidacion(
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (!bindingResult.hasErrors()) {
            return false;
        }
        FieldError fieldError = bindingResult.getFieldError();
        String detalle = fieldError != null
                ? "Dato inválido en '" + fieldError.getField() + "': verifique los valores ingresados."
                : "Datos de entrada inválidos. Verifique los campos obligatorios.";
        redirectAttributes.addFlashAttribute(ATTR_ERROR, detalle);
        return true;
    }
}
