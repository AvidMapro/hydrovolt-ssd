package ec.edu.uce.hydrovolt.dto.seguridad;

import ec.edu.uce.hydrovolt.model.enums.RolUsuario;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UsuarioCreateRequest(
        @NotBlank @Size(min = 3, max = 40) String username,
        @NotBlank @Size(min = 8, max = 100) String password,
        @NotNull RolUsuario rol,
        Integer plantaId
) {
}
