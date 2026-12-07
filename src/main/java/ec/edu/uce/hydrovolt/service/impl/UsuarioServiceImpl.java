package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.seguridad.UsuarioCreateRequest;
import ec.edu.uce.hydrovolt.model.Usuario;
import ec.edu.uce.hydrovolt.repository.PlantaRepository;
import ec.edu.uce.hydrovolt.repository.UsuarioRepository;
import ec.edu.uce.hydrovolt.service.UsuarioService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UsuarioServiceImpl implements UsuarioService {

    private static final String TODO_MSG = "TODO Sprint 1";

    private final UsuarioRepository usuarioRepository;
    private final PlantaRepository plantaRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioServiceImpl(
            UsuarioRepository usuarioRepository,
            PlantaRepository plantaRepository,
            PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.plantaRepository = plantaRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public List<Usuario> listarUsuarios() {
        throw new UnsupportedOperationException(TODO_MSG);
    }

    @Override
    public Usuario crearUsuario(UsuarioCreateRequest request) {
        throw new UnsupportedOperationException(TODO_MSG);
    }

    @Override
    public void cambiarEstado(Integer usuarioId, boolean activo) {
        throw new UnsupportedOperationException(TODO_MSG);
    }
}
