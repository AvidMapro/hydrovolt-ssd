package ec.edu.uce.hydrovolt.controller;

import ec.edu.uce.hydrovolt.dto.planta.AreaRequest;
import ec.edu.uce.hydrovolt.dto.planta.PlantaConfigRequest;
import ec.edu.uce.hydrovolt.dto.planta.PlantaResumenDto;
import ec.edu.uce.hydrovolt.exception.BusinessValidationException;
import ec.edu.uce.hydrovolt.exception.ResourceNotFoundException;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/planta")
public class PlantaController {

    private static final String REDIRECT_PLANTA = "redirect:/planta";
    private static final String ATTR_EXITO = "mensajeExito";
    private static final String ATTR_ERROR = "mensajeError";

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
        PlantaResumenDto resumen = plantaConfigService.obtenerResumenPlanta();

        model.addAttribute("resumen", resumen);
        model.addAttribute("planta", resumen.planta());
        model.addAttribute("areas", plantaConfigService.listarAreasPorPlanta(resumen.planta().getId()));
        model.addAttribute("generadores", catalogoEquiposService.listarGeneradores());
        model.addAttribute("upsList", catalogoEquiposService.listarUps());
        model.addAttribute("prioridades", PrioridadArea.values());

        return "planta/configuracion";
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

    @PostMapping("/areas/{id}/estado")
    public String cambiarEstadoArea(
            @PathVariable Integer id,
            @RequestParam boolean activo,
            RedirectAttributes redirectAttributes) {
        plantaConfigService.cambiarEstadoArea(id, activo);
        redirectAttributes.addFlashAttribute(
                ATTR_EXITO,
                activo ? "Área activada correctamente." : "Área desactivada correctamente.");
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
