package ec.edu.uce.hydrovolt.dto.simulacion;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record AprobacionP2Request(
        @NotNull Long planId,
        @NotEmpty List<Integer> areasP2AprobadasIds,
        boolean confirmarApagado
) {
}
