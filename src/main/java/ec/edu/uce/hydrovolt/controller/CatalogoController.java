package ec.edu.uce.hydrovolt.controller;

import ec.edu.uce.hydrovolt.dto.catalogo.GeneradorRequest;
import ec.edu.uce.hydrovolt.dto.catalogo.UpsRequest;
import ec.edu.uce.hydrovolt.exception.BusinessValidationException;
import ec.edu.uce.hydrovolt.exception.ResourceNotFoundException;
import ec.edu.uce.hydrovolt.service.CatalogoEquiposService;
import jakarta.validation.Valid;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping({"/admin/catalogo", "/catalogo"})
public class CatalogoController {

    private static final String REDIRECT_CATALOGO = "redirect:/admin/catalogo";
    private static final String ATTR_SUCCESS = "successMessage";
    private static final String ATTR_ERROR = "errorMessage";

    private final CatalogoEquiposService catalogoEquiposService;

    public CatalogoController(CatalogoEquiposService catalogoEquiposService) {
        this.catalogoEquiposService = catalogoEquiposService;
    }

    @ModelAttribute
    public void verificarPermisoAdmin(Authentication authentication) {
        if (authentication == null) {
            throw new AccessDeniedException("Autenticación requerida.");
        }
        boolean esAdmin = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_ADMIN"::equals);
        if (!esAdmin) {
            throw new AccessDeniedException("Acceso restringido al rol ADMIN.");
        }
    }

    @GetMapping
    public String verCatalogo(Model model) {
        model.addAttribute("generadores", catalogoEquiposService.listarGeneradores());
        model.addAttribute("upsList", catalogoEquiposService.listarUps());
        return "admin/catalogo";
    }

    @PostMapping("/generadores")
    public String crearGenerador(
            @Valid GeneradorRequest request,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (tieneErroresValidacion(bindingResult, redirectAttributes)) {
            return REDIRECT_CATALOGO;
        }
        catalogoEquiposService.crearGenerador(request);
        redirectAttributes.addFlashAttribute(ATTR_SUCCESS, "Generador registrado correctamente en el catálogo.");
        return REDIRECT_CATALOGO;
    }

    @PostMapping("/generadores/{id}")
    public String actualizarGenerador(
            @PathVariable Integer id,
            @Valid GeneradorRequest request,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (tieneErroresValidacion(bindingResult, redirectAttributes)) {
            return REDIRECT_CATALOGO;
        }
        catalogoEquiposService.actualizarGenerador(id, request);
        redirectAttributes.addFlashAttribute(ATTR_SUCCESS, "Generador actualizado correctamente.");
        return REDIRECT_CATALOGO;
    }

    @PostMapping("/generadores/{id}/eliminar")
    public String eliminarGenerador(@PathVariable Integer id, RedirectAttributes redirectAttributes) {
        catalogoEquiposService.eliminarGenerador(id);
        redirectAttributes.addFlashAttribute(ATTR_SUCCESS, "Generador eliminado del catálogo.");
        return REDIRECT_CATALOGO;
    }

    @PostMapping("/ups")
    public String crearUps(
            @Valid UpsRequest request,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (tieneErroresValidacion(bindingResult, redirectAttributes)) {
            return REDIRECT_CATALOGO;
        }
        catalogoEquiposService.crearUps(request);
        redirectAttributes.addFlashAttribute(ATTR_SUCCESS, "UPS registrada correctamente en el catálogo.");
        return REDIRECT_CATALOGO;
    }

    @PostMapping("/ups/{id}")
    public String actualizarUps(
            @PathVariable Integer id,
            @Valid UpsRequest request,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {
        if (tieneErroresValidacion(bindingResult, redirectAttributes)) {
            return REDIRECT_CATALOGO;
        }
        catalogoEquiposService.actualizarUps(id, request);
        redirectAttributes.addFlashAttribute(ATTR_SUCCESS, "UPS actualizada correctamente.");
        return REDIRECT_CATALOGO;
    }

    @PostMapping("/ups/{id}/eliminar")
    public String eliminarUps(@PathVariable Integer id, RedirectAttributes redirectAttributes) {
        catalogoEquiposService.eliminarUps(id);
        redirectAttributes.addFlashAttribute(ATTR_SUCCESS, "UPS eliminada del catálogo.");
        return REDIRECT_CATALOGO;
    }

    @ExceptionHandler({BusinessValidationException.class, ResourceNotFoundException.class})
    public String manejarExcepcionNegocio(RuntimeException ex, RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute(ATTR_ERROR, ex.getMessage());
        return REDIRECT_CATALOGO;
    }

    private boolean tieneErroresValidacion(BindingResult bindingResult, RedirectAttributes redirectAttributes) {
        if (!bindingResult.hasErrors()) {
            return false;
        }
        FieldError fieldError = bindingResult.getFieldError();
        String detalle = fieldError != null
                ? "Dato inválido en '" + fieldError.getField() + "': verifique los rangos permitidos."
                : "Datos de entrada inválidos. Verifique los campos obligatorios y rangos.";
        redirectAttributes.addFlashAttribute(ATTR_ERROR, detalle);
        return true;
    }
}
