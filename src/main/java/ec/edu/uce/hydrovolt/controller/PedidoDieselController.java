package ec.edu.uce.hydrovolt.controller;

import ec.edu.uce.hydrovolt.dto.pedido.PedidoDieselRequest;
import ec.edu.uce.hydrovolt.service.PedidoDieselService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/pedidos")
public class PedidoDieselController {

    private final PedidoDieselService pedidoDieselService;

    public PedidoDieselController(PedidoDieselService pedidoDieselService) {
        this.pedidoDieselService = pedidoDieselService;
    }

    @GetMapping
    public String formularioPedido(@RequestParam(required = false) Long planId, Model model) {
        model.addAttribute("planId", planId);
        return "pedidos/index";
    }

    @PostMapping
    public String registrarPedido(@Valid PedidoDieselRequest request, Model model) {
        model.addAttribute("orden", pedidoDieselService.registrarPedido(request));
        return "pedidos/index";
    }
}
