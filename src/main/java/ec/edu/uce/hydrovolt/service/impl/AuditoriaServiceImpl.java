package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.model.Auditoria;
import ec.edu.uce.hydrovolt.repository.AuditoriaRepository;
import ec.edu.uce.hydrovolt.repository.UsuarioRepository;
import ec.edu.uce.hydrovolt.service.AuditoriaService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
public class AuditoriaServiceImpl implements AuditoriaService {

    private static final String TODO_MSG = "TODO Sprint 1";

    private final AuditoriaRepository auditoriaRepository;
    private final UsuarioRepository usuarioRepository;

    public AuditoriaServiceImpl(
            AuditoriaRepository auditoriaRepository,
            UsuarioRepository usuarioRepository) {
        this.auditoriaRepository = auditoriaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public void registrar(Integer usuarioId, String accion, String entidad, Long idRegistro, String detalle) {
        throw new UnsupportedOperationException(TODO_MSG);
    }

    @Override
    public Page<Auditoria> listar(Pageable pageable) {
        throw new UnsupportedOperationException(TODO_MSG);
    }
}
