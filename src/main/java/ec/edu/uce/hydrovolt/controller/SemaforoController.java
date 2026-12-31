package ec.edu.uce.hydrovolt.controller;

import ec.edu.uce.hydrovolt.service.SemaforoService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SemaforoController {

    private final SemaforoService semaforoService;

    public SemaforoController(SemaforoService semaforoService) {
        this.semaforoService = semaforoService;
    }

    @GetMapping("/planta/semaforo")
    public String consultarSemaforo(Model model) {

        model.addAttribute("resumenes",
                semaforoService.obtenerEstadoActualEmbalses());

        model.addAttribute("reglas",
                semaforoService.listarReglas());

        return "semaforo/consulta";
    }
}