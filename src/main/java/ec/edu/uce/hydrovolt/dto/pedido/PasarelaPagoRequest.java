package ec.edu.uce.hydrovolt.dto.pedido;

import java.math.BigDecimal;

public record PasarelaPagoRequest(
        String ruc,
        BigDecimal montoUsd,
        BigDecimal galones,
        String numeroTarjeta,
        String referencia
) {
}
