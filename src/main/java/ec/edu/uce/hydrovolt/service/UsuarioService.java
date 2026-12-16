package ec.edu.uce.hydrovolt.service;

import ec.edu.uce.hydrovolt.dto.seguridad.UsuarioCreateRequest;
import ec.edu.uce.hydrovolt.model.Planta;
import ec.edu.uce.hydrovolt.model.Usuario;

import java.util.List;

public interface UsuarioService {

    List<Usuario> listarUsuarios();

    List<Planta> listarPlantas();

    Usuario crearUsuario(UsuarioCreateRequest request);

    void cambiarEstado(Integer usuarioId, boolean activo);
}
