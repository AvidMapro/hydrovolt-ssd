package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.pedido.PasarelaPagoRequest;
import ec.edu.uce.hydrovolt.dto.pedido.PasarelaPagoResponse;
import ec.edu.uce.hydrovolt.service.PasarelaPagoClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class PasarelaPagoClientImpl implements PasarelaPagoClient {

    private static final String TODO_MSG = "TODO Sprint 3";

    private final RestClient pasarelaPagoRestClient;

    public PasarelaPagoClientImpl(@Qualifier("pasarelaPagoRestClient") RestClient pasarelaPagoRestClient) {
        this.pasarelaPagoRestClient = pasarelaPagoRestClient;
    }

    @Override
    public PasarelaPagoResponse autorizarPago(PasarelaPagoRequest request) {
        throw new UnsupportedOperationException(TODO_MSG);
    }
}
