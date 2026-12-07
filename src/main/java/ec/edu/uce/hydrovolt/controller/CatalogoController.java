package ec.edu.uce.hydrovolt.controller;

import ec.edu.uce.hydrovolt.dto.catalogo.GeneradorRequest;
import ec.edu.uce.hydrovolt.dto.catalogo.UpsRequest;
import ec.edu.uce.hydrovolt.service.CatalogoEquiposService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/catalogo")
public class CatalogoController {

    private final CatalogoEquiposService catalogoEquiposService;

    public CatalogoController(CatalogoEquiposService catalogoEquiposService) {
        this.catalogoEquiposService = catalogoEquiposService;
    }

    @GetMapping
    public String verCatalogo(Model model) {
        model.addAttribute("generadores", catalogoEquiposService.listarGeneradores());
        model.addAttribute("upsList", catalogoEquiposService.listarUps());
        return "catalogo/index";
    }

    @PostMapping("/generadores")
    public String crearGenerador(@Valid GeneradorRequest request) {
        catalogoEquiposService.crearGenerador(request);
        return "redirect:/catalogo";
    }

    @PostMapping("/generadores/{id}/eliminar")
    public String eliminarGenerador(@PathVariable Integer id) {
        catalogoEquiposService.eliminarGenerador(id);
        return "redirect:/catalogo";
    }

    @PostMapping("/ups")
    public String crearUps(@Valid UpsRequest request) {
        catalogoEquiposService.crearUps(request);
        return "redirect:/catalogo";
    }

    @PostMapping("/ups/{id}/eliminar")
    public String eliminarUps(@PathVariable Integer id) {
        catalogoEquiposService.eliminarUps(id);
        return "redirect:/catalogo";
    }
}
