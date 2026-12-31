package ec.edu.uce.hydrovolt.controller;

import ec.edu.uce.hydrovolt.dto.embalse.ConfiguracionClimaticaRequest;
import ec.edu.uce.hydrovolt.dto.embalse.ReglaSemaforoRequest;
import ec.edu.uce.hydrovolt.service.ConfiguracionClimaticaService;
import ec.edu.uce.hydrovolt.service.SemaforoAdministracionService;
import ec.edu.uce.hydrovolt.service.SemaforoService;

import ec.edu.uce.hydrovolt.exception.BusinessValidationException;
import ec.edu.uce.hydrovolt.exception.ResourceNotFoundException;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/semaforo")
public class SemaforoAdminController {

    private static final String REDIRECT =
            "redirect:/admin/semaforo";

    private final SemaforoService semaforoService;
    private final ConfiguracionClimaticaService configuracionService;
    private final SemaforoAdministracionService administracionService;

    public SemaforoAdminController(
            SemaforoService semaforoService,
            ConfiguracionClimaticaService configuracionService,
            SemaforoAdministracionService administracionService) {

        this.semaforoService = semaforoService;
        this.configuracionService = configuracionService;
        this.administracionService = administracionService;
    }

    @GetMapping
    public String administrar(Model model) {

        model.addAttribute("reglas",
                semaforoService.listarReglas());

        model.addAttribute("configuracion",
                configuracionService.obtenerConfiguracion());

        model.addAttribute("resumenes",
                semaforoService.obtenerEstadoActualEmbalses());

        return "semaforo/administracion";
    }

    @PostMapping("/reglas/{id}")
    public String actualizarRegla(
            @PathVariable Integer id,
            @Valid @ModelAttribute ReglaSemaforoRequest solicitud,
            BindingResult resultado,
            RedirectAttributes atributos) {

        if (resultado.hasErrors()) {
            atributos.addFlashAttribute("mensajeError",
                    "Revise los valores de la regla.");
            return REDIRECT;
        }

        administracionService.actualizarRegla(id, solicitud);

        atributos.addFlashAttribute("mensajeExito",
                "Regla actualizada correctamente.");

        return REDIRECT;
    }

    @PostMapping("/configuracion")
    public String actualizarConfiguracion(
            @Valid @ModelAttribute ConfiguracionClimaticaRequest solicitud,
            BindingResult resultado,
            RedirectAttributes atributos) {

        if (resultado.hasErrors()) {
            atributos.addFlashAttribute("mensajeError",
                    "Revise los parametros climaticos.");
            return REDIRECT;
        }

        administracionService.actualizarConfiguracion(solicitud);

        atributos.addFlashAttribute("mensajeExito",
                "Configuracion climatica actualizada.");

        return REDIRECT;
    }

    @PostMapping("/clima/{id}")
    public String actualizarClima(
            @PathVariable Integer id,
            RedirectAttributes atributos) {

        var pronostico = administracionService.actualizarClima(id);

        if (pronostico.estimada()) {
            atributos.addFlashAttribute("mensajeAdvertencia",
                    "Consulta finalizada sin pronostico en vivo: "
                            + pronostico.tendencia());
        } else {
            atributos.addFlashAttribute("mensajeExito",
                    "Pronostico actualizado desde Open-Meteo.");
        }

        return REDIRECT;
    }

    @ExceptionHandler({
            BusinessValidationException.class,
            ResourceNotFoundException.class,
            IllegalArgumentException.class
    })
    public String manejarError(
            RuntimeException excepcion,
            RedirectAttributes atributos) {

        atributos.addFlashAttribute(
                "mensajeError",
                excepcion.getMessage());

        return REDIRECT;
    }
}