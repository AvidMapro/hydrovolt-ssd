package ec.edu.uce.hydrovolt.controller;

import ec.edu.uce.hydrovolt.dto.embalse.LecturaEmbalseRequest;
import ec.edu.uce.hydrovolt.dto.embalse.ReglaSemaforoRequest;
import ec.edu.uce.hydrovolt.service.EmbalseService;
import ec.edu.uce.hydrovolt.service.SemaforoService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

@Controller
@RequestMapping("/embalses")
public class EmbalseController {

    private final EmbalseService embalseService;
    private final SemaforoService semaforoService;

    public EmbalseController(EmbalseService embalseService, SemaforoService semaforoService) {
        this.embalseService = embalseService;
        this.semaforoService = semaforoService;
    }

    @GetMapping
    public String panelEmbalses(Model model) {
        model.addAttribute("embalses", embalseService.listarEmbalses());
        model.addAttribute("semaforos", semaforoService.obtenerEstadoActualEmbalses());
        model.addAttribute("reglas", semaforoService.listarReglas());
        return "embalses/index";
    }

    @PostMapping("/lecturas")
    public String registrarLectura(@Valid LecturaEmbalseRequest request) {
        embalseService.registrarLectura(request);
        return "redirect:/embalses";
    }

    @PostMapping("/{id}/importar-csv")
    public String importarCsv(@PathVariable Integer id, @RequestParam("archivo") MultipartFile archivo) {
        embalseService.importarCsv(id, archivo);
        return "redirect:/embalses";
    }

    @PostMapping("/reglas/{id}")
    public String actualizarRegla(@PathVariable Integer id, @Valid ReglaSemaforoRequest request) {
        semaforoService.actualizarRegla(id, request);
        return "redirect:/embalses";
    }
}
