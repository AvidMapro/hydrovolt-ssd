package ec.edu.uce.hydrovolt.controller;

import ec.edu.uce.hydrovolt.dto.seguridad.UsuarioCreateRequest;
import ec.edu.uce.hydrovolt.exception.BusinessValidationException;
import ec.edu.uce.hydrovolt.exception.ResourceNotFoundException;
import ec.edu.uce.hydrovolt.model.Usuario;
import ec.edu.uce.hydrovolt.model.enums.RolUsuario;
import ec.edu.uce.hydrovolt.service.UsuarioService;
import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.List;

@Controller
@RequestMapping({"/usuarios", "/admin/usuarios"})
public class UsuarioController {

    private static final String REDIRECT_USUARIOS = "redirect:/usuarios";
    private static final String ATTR_EXITO = "mensajeExito";
    private static final String ATTR_ERROR = "mensajeError";

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public String listar(Model model, Principal principal) {

        List<Usuario> usuarios = usuarioService.listarUsuarios();

        long activos = usuarios.stream()
                .filter(Usuario::isActivo)
                .count();

        model.addAttribute("usuarios", usuarios);
        model.addAttribute("plantas", usuarioService.listarPlantas());
        model.addAttribute("roles", RolUsuario.values());

        model.addAttribute("totalUsuarios", usuarios.size());
        model.addAttribute("usuariosActivos", activos);
        model.addAttribute("usuariosInactivos", usuarios.size() - activos);

        model.addAttribute("usuarioActual", principal.getName());

        return "usuarios/index";
    }

    @PostMapping
    public String crear(
            @Valid UsuarioCreateRequest request,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute(
                    ATTR_ERROR,
                    "Verifique los campos obligatorios y los datos ingresados."
            );

            return REDIRECT_USUARIOS;
        }

        usuarioService.crearUsuario(request);

        redirectAttributes.addFlashAttribute(
                ATTR_EXITO,
                "Usuario registrado correctamente."
        );

        return REDIRECT_USUARIOS;
    }

    @PostMapping("/{id}/estado")
    public String cambiarEstado(
            @PathVariable Integer id,
            @RequestParam boolean activo,
            RedirectAttributes redirectAttributes) {

        usuarioService.cambiarEstado(id, activo);

        redirectAttributes.addFlashAttribute(
                ATTR_EXITO,
                activo
                        ? "Usuario activado correctamente."
                        : "Usuario desactivado correctamente."
        );

        return REDIRECT_USUARIOS;
    }

    @ExceptionHandler({
            IllegalArgumentException.class,
            BusinessValidationException.class,
            ResourceNotFoundException.class
    })
    public String manejarError(
            RuntimeException exception,
            RedirectAttributes redirectAttributes) {

        redirectAttributes.addFlashAttribute(
                ATTR_ERROR,
                exception.getMessage()
        );

        return REDIRECT_USUARIOS;
    }
}
