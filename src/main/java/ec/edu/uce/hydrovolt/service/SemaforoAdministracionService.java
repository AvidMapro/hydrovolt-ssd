package ec.edu.uce.hydrovolt.service;

import ec.edu.uce.hydrovolt.dto.embalse.ConfiguracionClimaticaRequest;
import ec.edu.uce.hydrovolt.dto.embalse.PronosticoLluviaDto;
import ec.edu.uce.hydrovolt.dto.embalse.ReglaSemaforoRequest;
import ec.edu.uce.hydrovolt.model.Usuario;
import ec.edu.uce.hydrovolt.repository.UsuarioRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SemaforoAdministracionService {

    private final SemaforoService semaforoService;
    private final ConfiguracionClimaticaService configuracionService;
    private final OpenMeteoClient openMeteoClient;
    private final UsuarioRepository usuarioRepository;
    private final AuditoriaService auditoriaService;

    public SemaforoAdministracionService(
            SemaforoService semaforoService,
            ConfiguracionClimaticaService configuracionService,
            OpenMeteoClient openMeteoClient,
            UsuarioRepository usuarioRepository,
            AuditoriaService auditoriaService) {

        this.semaforoService = semaforoService;
        this.configuracionService = configuracionService;
        this.openMeteoClient = openMeteoClient;
        this.usuarioRepository = usuarioRepository;
        this.auditoriaService = auditoriaService;
    }

    @Transactional
    public void actualizarRegla(
            Integer id,
            ReglaSemaforoRequest solicitud) {

        Usuario responsable = obtenerAdministrador();

        var anteriores = semaforoService.listarReglas()
                .stream()
                .map(r -> r.getColor() + ": "
                        + r.getDiasMin() + " - "
                        + r.getDiasMax() + " dias; horas: "
                        + r.getHorasCorteMin() + " - "
                        + r.getHorasCorteMax())
                .toList();

        semaforoService.actualizarRegla(id, solicitud);

        var actuales = semaforoService.listarReglas()
                .stream()
                .map(r -> r.getColor() + ": "
                        + r.getDiasMin() + " - "
                        + r.getDiasMax() + " dias; horas: "
                        + r.getHorasCorteMin() + " - "
                        + r.getHorasCorteMax())
                .toList();

        auditoriaService.registrar(
                responsable.getId(),
                "ACTUALIZAR",
                "ReglaSemaforo",
                id.longValue(),
                "Reglas anteriores: " + anteriores
                        + ". Reglas actuales: " + actuales);
    }

    @Transactional
    public void actualizarConfiguracion(
            ConfiguracionClimaticaRequest solicitud) {

        Usuario responsable = obtenerAdministrador();

        var anterior = configuracionService.obtenerConfiguracion();

        var actual = configuracionService
                .actualizarConfiguracion(solicitud);

        auditoriaService.registrar(
                responsable.getId(),
                "ACTUALIZAR",
                "ConfiguracionClimaticaSemaforo",
                actual.id().longValue(),
                "Configuracion anterior: " + anterior
                        + ". Configuracion actual: " + actual);
    }

    @Transactional
    public PronosticoLluviaDto actualizarClima(Integer id) {

        Usuario responsable = obtenerAdministrador();

        var pronostico = openMeteoClient.consultarPronostico7Dias(id);

        auditoriaService.registrar(
                responsable.getId(),
                "ACTUALIZAR",
                "Embalse",
                id.longValue(),
                "Consulta climatica. Lluvia 7 dias: "
                        + pronostico.lluvia7dMm()
                        + " mm. Estimada: "
                        + pronostico.estimada()
                        + ". Estado: "
                        + pronostico.tendencia());

        return pronostico;
    }

    private Usuario obtenerAdministrador() {

        Authentication autenticacion = SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (autenticacion == null
                || !autenticacion.isAuthenticated()
                || autenticacion.getAuthorities().stream()
                .noneMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()))) {

            throw new AccessDeniedException(
                    "Operacion exclusiva del administrador");
        }

        Usuario usuario = usuarioRepository
                .findByUsername(autenticacion.getName())
                .orElseThrow(() -> new AccessDeniedException(
                        "Usuario responsable no encontrado"));

        if (!usuario.isActivo()
                || !"ADMIN".equals(usuario.getRol().name())) {

            throw new AccessDeniedException(
                    "Usuario sin permisos administrativos");
        }

        return usuario;
    }
}