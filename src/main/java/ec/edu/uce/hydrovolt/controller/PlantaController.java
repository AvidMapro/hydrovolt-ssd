package ec.edu.uce.hydrovolt.controller;

import ec.edu.uce.hydrovolt.dto.planta.AreaRequest;
import ec.edu.uce.hydrovolt.dto.planta.PlantaConfigRequest;
import ec.edu.uce.hydrovolt.model.Planta;
import ec.edu.uce.hydrovolt.service.PlantaConfigService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/planta")
public class PlantaController {

    private final PlantaConfigService plantaConfigService;

    public PlantaController(PlantaConfigService plantaConfigService) {
        this.plantaConfigService = plantaConfigService;
    }

    @GetMapping
    public String verConfiguracion(Model model) {
        Planta planta = plantaConfigService.obtenerPlantaPrincipal();
        model.addAttribute("planta", planta);
        model.addAttribute("areas", plantaConfigService.listarAreasPorPlanta(planta.getId()));
        return "planta/index";
    }

    @PostMapping("/{id}")
    public String actualizarPlanta(@PathVariable Integer id, @Valid PlantaConfigRequest request) {
        plantaConfigService.actualizarPlanta(id, request);
        return "redirect:/planta";
    }

    @PostMapping("/areas")
    public String guardarArea(@Valid AreaRequest request) {
        plantaConfigService.guardarArea(request);
        return "redirect:/planta";
    }
}
