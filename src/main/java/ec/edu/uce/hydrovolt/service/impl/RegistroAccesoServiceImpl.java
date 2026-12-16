
package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.model.RegistroAcceso;
import ec.edu.uce.hydrovolt.model.Usuario;
import ec.edu.uce.hydrovolt.model.enums.ResultadoAcceso;
import ec.edu.uce.hydrovolt.repository.RegistroAccesoRepository;
import ec.edu.uce.hydrovolt.repository.UsuarioRepository;
import ec.edu.uce.hydrovolt.service.RegistroAccesoService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class RegistroAccesoServiceImpl implements RegistroAccesoService {

    private static final int MAX_INTENTOS = 5;
    private static final int MINUTOS_BLOQUEO = 10;
    private static final int MAX_USERNAME = 40;

    private final RegistroAccesoRepository registroAccesoRepository;
    private final UsuarioRepository usuarioRepository;

    public RegistroAccesoServiceImpl(
            RegistroAccesoRepository registroAccesoRepository,
            UsuarioRepository usuarioRepository) {
        this.registroAccesoRepository = registroAccesoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    @Transactional
    public void registrarExitoso(String username) {

        Usuario usuario = usuarioRepository
                .findByUsernameForUpdate(username)
                .orElseThrow(() -> new IllegalStateException(
                        "Usuario autenticado no encontrado"));

        usuario.setIntentosFallidos(0);
        usuario.setBloqueadoHasta(null);

        usuarioRepository.save(usuario);

        guardarRegistro(
                usuario,
                username,
                ResultadoAcceso.EXITOSO,
                LocalDateTime.now());
    }

    @Override
    @Transactional
    public void registrarFallido(String username) {

        Usuario usuario = username == null
                ? null
                : usuarioRepository
                        .findByUsernameForUpdate(username)
                        .orElse(null);

        LocalDateTime ahora = LocalDateTime.now();

        ResultadoAcceso resultado = ResultadoAcceso.FALLIDO;

        if (usuario != null) {
            resultado = procesarFallo(usuario, ahora);
        }

        guardarRegistro(usuario, username, resultado, ahora);
    }

    private ResultadoAcceso procesarFallo(
            Usuario usuario, LocalDateTime ahora) {

        if (usuario.getBloqueadoHasta() != null
                && usuario.getBloqueadoHasta().isAfter(ahora)) {
            return ResultadoAcceso.BLOQUEADO;
        }

        if (!usuario.isActivo()) {
            return ResultadoAcceso.FALLIDO;
        }

        if (usuario.getBloqueadoHasta() != null) {
            usuario.setIntentosFallidos(0);
            usuario.setBloqueadoHasta(null);
        }

        int intentos = usuario.getIntentosFallidos() + 1;
        usuario.setIntentosFallidos(intentos);

        ResultadoAcceso resultado = ResultadoAcceso.FALLIDO;

        if (intentos >= MAX_INTENTOS) {
            usuario.setBloqueadoHasta(
                    ahora.plusMinutes(MINUTOS_BLOQUEO));

            resultado = ResultadoAcceso.BLOQUEADO;
        }

        usuarioRepository.save(usuario);

        return resultado;
    }

    private void guardarRegistro(
            Usuario usuario,
            String username,
            ResultadoAcceso resultado,
            LocalDateTime fechaHora) {

        RegistroAcceso registro = new RegistroAcceso();

        registro.setUsuario(usuario);
        registro.setUsernameIntentado(normalizarUsername(username));
        registro.setFechaHora(fechaHora);
        registro.setResultado(resultado);

        registroAccesoRepository.save(registro);
    }

    private String normalizarUsername(String username) {
        if (username == null) {
            return "";
        }

        return username.length() > MAX_USERNAME
                ? username.substring(0, MAX_USERNAME)
                : username;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<RegistroAcceso> listar(Pageable pageable) {
        return registroAccesoRepository
                .findAllByOrderByFechaHoraDesc(pageable);
    }
}
