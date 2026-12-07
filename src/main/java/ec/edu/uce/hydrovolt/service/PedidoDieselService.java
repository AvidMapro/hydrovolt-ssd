package ec.edu.uce.hydrovolt.service;

import ec.edu.uce.hydrovolt.dto.pedido.PedidoDieselRequest;
import ec.edu.uce.hydrovolt.model.OrdenDiesel;

public interface PedidoDieselService {

    OrdenDiesel registrarPedido(PedidoDieselRequest request);
}
