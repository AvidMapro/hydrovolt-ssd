package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.model.RegistroAcceso;
import ec.edu.uce.hydrovolt.repository.RegistroAccesoRepository;
import ec.edu.uce.hydrovolt.repository.UsuarioRepository;
import ec.edu.uce.hydrovolt.service.RegistroAccesoService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
public class RegistroAccesoServiceImpl implements RegistroAccesoService {

    private static final String TODO_MSG = "TODO Sprint 1";

    private final RegistroAccesoRepository registroAccesoRepository;
    private final UsuarioRepository usuarioRepository;

    public RegistroAccesoServiceImpl(
            RegistroAccesoRepository registroAccesoRepository,
            UsuarioRepository usuarioRepository) {
        this.registroAccesoRepository = registroAccesoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public void registrarExitoso(String username) {
        throw new UnsupportedOperationException(TODO_MSG);
    }

    @Override
    public void registrarFallido(String username) {
        throw new UnsupportedOperationException(TODO_MSG);
    }

    @Override
    public Page<RegistroAcceso> listar(Pageable pageable) {
        throw new UnsupportedOperationException(TODO_MSG);
    }
}
