package ec.edu.uce.hydrovolt.controller;

import ec.edu.uce.hydrovolt.dto.seguridad.UsuarioCreateRequest;
import ec.edu.uce.hydrovolt.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/usuarios")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("usuarios", usuarioService.listarUsuarios());
        return "usuarios/index";
    }

    @PostMapping
    public String crear(@Valid UsuarioCreateRequest request) {
        usuarioService.crearUsuario(request);
        return "redirect:/usuarios";
    }

    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Integer id, @RequestParam boolean activo) {
        usuarioService.cambiarEstado(id, activo);
        return "redirect:/usuarios";
    }
}
