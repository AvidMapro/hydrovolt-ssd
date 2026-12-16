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
@RequestMapping({"/auditoria", "/admin/auditoria"})
public class AuditoriaController {

    private static final int TAMANO_PAGINA = 20;

    private final AuditoriaService auditoriaService;
    private final RegistroAccesoService registroAccesoService;

    public AuditoriaController(
            AuditoriaService auditoriaService,
            RegistroAccesoService registroAccesoService) {

        this.auditoriaService = auditoriaService;
        this.registroAccesoService = registroAccesoService;
    }

    @GetMapping
    public String listar(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "0") int pageAccesos,
            Model model) {

        model.addAttribute("auditorias",
                auditoriaService.listar(
                        PageRequest.of(
                                Math.max(0, page),
                                TAMANO_PAGINA)));

        model.addAttribute("accesos",
                registroAccesoService.listar(
                        PageRequest.of(
                                Math.max(0, pageAccesos),
                                TAMANO_PAGINA)));

        return "auditoria/index";
    }
}
