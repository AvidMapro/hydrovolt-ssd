package ec.edu.uce.hydrovolt.controller;

import ec.edu.uce.hydrovolt.dto.simulacion.AprobacionP2Request;
import ec.edu.uce.hydrovolt.dto.simulacion.SimulacionRequest;
import ec.edu.uce.hydrovolt.service.DeslastreService;
import ec.edu.uce.hydrovolt.service.HojaRutaCostosService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/simulacion")
public class SimulacionController {

    private final DeslastreService deslastreService;
    private final HojaRutaCostosService hojaRutaCostosService;

    public SimulacionController(
            DeslastreService deslastreService,
            HojaRutaCostosService hojaRutaCostosService) {
        this.deslastreService = deslastreService;
        this.hojaRutaCostosService = hojaRutaCostosService;
    }

    @GetMapping
    public String pantallaSimulacion() {
        return "simulacion/index";
    }

    @PostMapping
    public String ejecutarSimulacion(@Valid SimulacionRequest request, Authentication auth, Model model) {
        model.addAttribute("plan", deslastreService.simularPlanApagado(request, auth.getName()));
        return "simulacion/index";
    }

    @PostMapping("/aprobar-p2")
    public String aprobarP2(@Valid AprobacionP2Request request, Authentication auth, Model model) {
        model.addAttribute("plan", deslastreService.aprobarAreasP2(request, auth.getName()));
        return "simulacion/index";
    }

    @GetMapping("/{planId}/hoja-ruta")
    public String verHojaRuta(@PathVariable Long planId, Model model) {
        model.addAttribute("hojaRuta", hojaRutaCostosService.generarHojaRuta(planId));
        return "simulacion/hoja-ruta";
    }
}
