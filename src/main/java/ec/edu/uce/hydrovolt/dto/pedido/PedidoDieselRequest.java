package ec.edu.uce.hydrovolt.dto.pedido;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record PedidoDieselRequest(
        @NotNull Long planId,
        @NotNull @DecimalMin("0.01") BigDecimal cantidadGal,
        @NotNull @DecimalMin("0.01") BigDecimal precioGalon,
        @NotBlank @Size(min = 12, max = 19) String numeroTarjeta
) {
}
