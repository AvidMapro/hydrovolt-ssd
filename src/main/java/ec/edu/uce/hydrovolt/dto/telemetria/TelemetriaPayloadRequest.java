package ec.edu.uce.hydrovolt.dto.telemetria;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record TelemetriaPayloadRequest(
        @NotNull Integer plantaId,
        @NotNull LocalDateTime fechaHora,
        @NotNull BigDecimal galonesTanque,
        @NotBlank String origen,
        @NotEmpty @Valid List<LecturaAreaPayload> areas
) {
}
