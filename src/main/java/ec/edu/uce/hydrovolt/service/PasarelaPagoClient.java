package ec.edu.uce.hydrovolt.service;

import ec.edu.uce.hydrovolt.dto.pedido.PasarelaPagoRequest;
import ec.edu.uce.hydrovolt.dto.pedido.PasarelaPagoResponse;

public interface PasarelaPagoClient {

    PasarelaPagoResponse autorizarPago(PasarelaPagoRequest request);
}
