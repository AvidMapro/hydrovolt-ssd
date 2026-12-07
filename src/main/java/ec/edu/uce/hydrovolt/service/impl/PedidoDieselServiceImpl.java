package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.pedido.PedidoDieselRequest;
import ec.edu.uce.hydrovolt.model.OrdenDiesel;
import ec.edu.uce.hydrovolt.repository.OrdenDieselRepository;
import ec.edu.uce.hydrovolt.repository.PlanApagadoRepository;
import ec.edu.uce.hydrovolt.service.PasarelaPagoClient;
import ec.edu.uce.hydrovolt.service.PedidoDieselService;
import org.springframework.stereotype.Service;

@Service
public class PedidoDieselServiceImpl implements PedidoDieselService {

    private static final String TODO_MSG = "TODO Sprint 3";

    private final OrdenDieselRepository ordenDieselRepository;
    private final PlanApagadoRepository planApagadoRepository;
    private final PasarelaPagoClient pasarelaPagoClient;

    public PedidoDieselServiceImpl(
            OrdenDieselRepository ordenDieselRepository,
            PlanApagadoRepository planApagadoRepository,
            PasarelaPagoClient pasarelaPagoClient) {
        this.ordenDieselRepository = ordenDieselRepository;
        this.planApagadoRepository = planApagadoRepository;
        this.pasarelaPagoClient = pasarelaPagoClient;
    }

    @Override
    public OrdenDiesel registrarPedido(PedidoDieselRequest request) {
        throw new UnsupportedOperationException(TODO_MSG);
    }
}
