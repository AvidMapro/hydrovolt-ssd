package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.exception.BusinessValidationException;
import ec.edu.uce.hydrovolt.exception.ResourceNotFoundException;
import ec.edu.uce.hydrovolt.model.Auditoria;
import ec.edu.uce.hydrovolt.model.Usuario;
import ec.edu.uce.hydrovolt.repository.AuditoriaRepository;
import ec.edu.uce.hydrovolt.repository.UsuarioRepository;
import ec.edu.uce.hydrovolt.service.AuditoriaService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class AuditoriaServiceImpl implements AuditoriaService {

    private final AuditoriaRepository auditoriaRepository;
    private final UsuarioRepository usuarioRepository;

    public AuditoriaServiceImpl(
            AuditoriaRepository auditoriaRepository,
            UsuarioRepository usuarioRepository) {
        this.auditoriaRepository = auditoriaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    @Transactional
    public void registrar(
            Integer usuarioId,
            String accion,
            String entidad,
            Long idRegistro,
            String detalle) {

        validarDatos(usuarioId, accion, entidad, idRegistro);

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Usuario responsable no encontrado"));

        Auditoria auditoria = new Auditoria();

        auditoria.setUsuario(usuario);
        auditoria.setFechaHora(LocalDateTime.now());
        auditoria.setAccion(accion.trim());
        auditoria.setEntidad(entidad.trim());
        auditoria.setIdRegistro(idRegistro);
        auditoria.setDetalle(detalle);

        auditoriaRepository.save(auditoria);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Auditoria> listar(Pageable pageable) {
        return auditoriaRepository
                .findAllByOrderByFechaHoraDesc(pageable);
    }

    private void validarDatos(
            Integer usuarioId,
            String accion,
            String entidad,
            Long idRegistro) {

        if (usuarioId == null || usuarioId <= 0) {
            throw new BusinessValidationException(
                    "El usuario responsable es obligatorio");
        }

        if (accion == null || accion.isBlank()
                || accion.trim().length() > 20) {
            throw new BusinessValidationException(
                    "La accion debe contener entre 1 y 20 caracteres");
        }

        if (entidad == null || entidad.isBlank()
                || entidad.trim().length() > 40) {
            throw new BusinessValidationException(
                    "La entidad debe contener entre 1 y 40 caracteres");
        }

        if (idRegistro == null || idRegistro <= 0) {
            throw new BusinessValidationException(
                    "El identificador del registro no es valido");
        }
    }
}
