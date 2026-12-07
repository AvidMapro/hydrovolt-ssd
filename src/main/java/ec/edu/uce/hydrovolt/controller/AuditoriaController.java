package ec.edu.uce.hydrovolt.controller;

import ec.edu.uce.hydrovolt.service.AuditoriaService;
import ec.edu.uce.hydrovolt.service.RegistroAccesoService;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/auditoria")
public class AuditoriaController {

    private final AuditoriaService auditoriaService;
    private final RegistroAccesoService registroAccesoService;

    public AuditoriaController(
            AuditoriaService auditoriaService,
            RegistroAccesoService registroAccesoService) {
        this.auditoriaService = auditoriaService;
        this.registroAccesoService = registroAccesoService;
    }

    @GetMapping
    public String verAuditoria(@RequestParam(defaultValue = "0") int page, Model model) {
        PageRequest pageable = PageRequest.of(page, 20);
        model.addAttribute("auditorias", auditoriaService.listar(pageable));
        model.addAttribute("accesos", registroAccesoService.listar(pageable));
        return "auditoria/index";
    }
}
