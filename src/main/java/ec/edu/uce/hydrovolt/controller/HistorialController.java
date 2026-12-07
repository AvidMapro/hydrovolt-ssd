package ec.edu.uce.hydrovolt.controller;

import ec.edu.uce.hydrovolt.service.HistorialSimulacionService;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;

@Controller
@RequestMapping("/historial")
public class HistorialController {

    private final HistorialSimulacionService historialSimulacionService;

    public HistorialController(HistorialSimulacionService historialSimulacionService) {
        this.historialSimulacionService = historialSimulacionService;
    }

    @GetMapping
    public String listar(
            @RequestParam(defaultValue = "1") Integer plantaId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            @RequestParam(defaultValue = "0") int page,
            Model model) {
        model.addAttribute("planes", historialSimulacionService.buscarHistorial(
                plantaId, fechaInicio, fechaFin, PageRequest.of(page, 20)));
        return "historial/index";
    }

    @GetMapping("/{planId}")
    public String verDetalle(@PathVariable Long planId, Model model) {
        model.addAttribute("detalle", historialSimulacionService.obtenerDetallePlan(planId));
        return "historial/detalle";
    }
}
