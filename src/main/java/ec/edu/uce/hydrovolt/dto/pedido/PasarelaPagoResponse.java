package ec.edu.uce.hydrovolt.dto.pedido;

public record PasarelaPagoResponse(
        boolean aprobado,
        String estado,
        String codigoAutorizacion,
        String mensaje
) {
}
