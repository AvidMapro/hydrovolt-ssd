package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.seguridad.UsuarioCreateRequest;
import ec.edu.uce.hydrovolt.model.Planta;
import ec.edu.uce.hydrovolt.model.Usuario;
import ec.edu.uce.hydrovolt.model.enums.RolUsuario;
import ec.edu.uce.hydrovolt.repository.PlantaRepository;
import ec.edu.uce.hydrovolt.repository.UsuarioRepository;
import ec.edu.uce.hydrovolt.service.AuditoriaService;
import ec.edu.uce.hydrovolt.service.UsuarioService;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

@Service
public class UsuarioServiceImpl implements UsuarioService {

    private static final int MIN_PASSWORD = 8;
    private static final int MAX_PASSWORD_BYTES = 72;
    private static final String ENTIDAD_USUARIO = "Usuario";

    private final UsuarioRepository usuarioRepository;
    private final PlantaRepository plantaRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditoriaService auditoriaService;

    public UsuarioServiceImpl(
            UsuarioRepository usuarioRepository,
            PlantaRepository plantaRepository,
            PasswordEncoder passwordEncoder,
            AuditoriaService auditoriaService) {
        this.usuarioRepository = usuarioRepository;
        this.plantaRepository = plantaRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditoriaService = auditoriaService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Usuario> listarUsuarios() {
        return usuarioRepository.findAll(
                Sort.by(Sort.Direction.ASC, "username"));
    }


    @Override
    @Transactional(readOnly = true)
    public List<Planta> listarPlantas() {
        return plantaRepository.findAll(
                Sort.by(Sort.Direction.ASC, "nombre"));
    }

    @Override
    @Transactional
    public Usuario crearUsuario(UsuarioCreateRequest request) {

        String username = normalizarUsername(request.username());

        validarPassword(request.password());

        if (request.rol() == null) {
            throw new IllegalArgumentException(
                    "Debe seleccionar un rol");
        }

        if (usuarioRepository.existsByUsernameIgnoreCase(username)) {
            throw new IllegalArgumentException(
                    "El nombre de usuario ya existe");
        }

        Planta planta = obtenerPlanta(
                request.rol(), request.plantaId());

        Usuario responsable = obtenerAdministradorActual();

        Usuario usuario = new Usuario();

        usuario.setUsername(username);
        usuario.setPasswordHash(
                passwordEncoder.encode(request.password()));
        usuario.setRol(request.rol());
        usuario.setPlanta(planta);
        usuario.setActivo(true);
        usuario.setIntentosFallidos(0);
        usuario.setBloqueadoHasta(null);

        Usuario guardado = usuarioRepository.save(usuario);

        auditoriaService.registrar(
                responsable.getId(),
                "CREAR",
                ENTIDAD_USUARIO,
                guardado.getId().longValue(),
                "Creacion del usuario " + guardado.getUsername()
        );

        return guardado;
    }

    @Override
    @Transactional
    public void cambiarEstado(Integer usuarioId, boolean activo) {

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Usuario no encontrado"));

        Usuario responsable = obtenerAdministradorActual();

        if (!activo && responsable.getId().equals(usuarioId)) {
            throw new IllegalArgumentException(
                    "No puede desactivar su propia cuenta");
        }

        if (usuario.isActivo() == activo) {
            return;
        }

        usuario.setActivo(activo);

        usuarioRepository.save(usuario);

        String accion = activo ? "ACTIVAR" : "DESACTIVAR";

        auditoriaService.registrar(
                responsable.getId(),
                accion,
                ENTIDAD_USUARIO,
                usuarioId.longValue(),
                accion + " usuario " + usuario.getUsername()
        );
    }

    private Usuario obtenerAdministradorActual() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException(
                    "Se requiere autenticacion");
        }

        Usuario responsable = usuarioRepository
                .findByUsername(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException(
                        "Usuario responsable no encontrado"));

        if (!responsable.isActivo()
                || responsable.getRol() != RolUsuario.ADMIN) {
            throw new AccessDeniedException(
                    "Se requieren permisos de administrador");
        }

        return responsable;
    }

    private String normalizarUsername(String username) {

        if (username == null) {
            throw new IllegalArgumentException(
                    "El nombre de usuario es obligatorio");
        }

        String normalizado = username.trim()
                .toLowerCase(Locale.ROOT);

        if (normalizado.length() < 3 || normalizado.length() > 40) {
            throw new IllegalArgumentException(
                    "El usuario debe tener entre 3 y 40 caracteres");
        }

        return normalizado;
    }

    private void validarPassword(String password) {

        if (password == null || password.isBlank()
                || password.length() < MIN_PASSWORD) {
            throw new IllegalArgumentException(
                    "La contraseña debe tener al menos 8 caracteres");
        }

        if (password.getBytes(StandardCharsets.UTF_8).length
                > MAX_PASSWORD_BYTES) {
            throw new IllegalArgumentException(
                    "La contraseña no puede superar los 72 bytes");
        }
    }

    private Planta obtenerPlanta(RolUsuario rol, Integer plantaId) {

        if (rol == RolUsuario.ADMIN) {
            return null;
        }

        if (plantaId == null) {
            throw new IllegalArgumentException(
                    "El jefe de planta debe tener una planta asignada");
        }

        return plantaRepository.findById(plantaId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "La planta seleccionada no existe"));
    }
}
