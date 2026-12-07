package ec.edu.uce.hydrovolt.controller;

import ec.edu.uce.hydrovolt.service.TelemetriaService;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

@Controller
@RequestMapping("/telemetria")
public class MonitorTelemetriaController {

    private final TelemetriaService telemetriaService;

    public MonitorTelemetriaController(TelemetriaService telemetriaService) {
        this.telemetriaService = telemetriaService;
    }

    @GetMapping
    public String verMonitor(
            @RequestParam(defaultValue = "1") Integer plantaId,
            @RequestParam(defaultValue = "0") int page,
            Model model) {
        model.addAttribute("monitor", telemetriaService.obtenerMonitorActual(plantaId));
        model.addAttribute("anomalias", telemetriaService.listarAnomalias(PageRequest.of(page, 20)));
        return "telemetria/monitor";
    }

    @PostMapping("/csv")
    public String cargarCsv(
            @RequestParam(defaultValue = "1") Integer plantaId,
            @RequestParam("archivo") MultipartFile archivo) {
        telemetriaService.procesarTelemetriaCsv(plantaId, archivo);
        return "redirect:/telemetria?plantaId=" + plantaId;
    }
}
