package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.embalse.LecturaEmbalseRequest;
import ec.edu.uce.hydrovolt.dto.embalse.SemaforoResumenDto;
import ec.edu.uce.hydrovolt.exception.BusinessValidationException;
import ec.edu.uce.hydrovolt.exception.ResourceNotFoundException;
import ec.edu.uce.hydrovolt.model.CurvaAlturaVolumen;
import ec.edu.uce.hydrovolt.model.Embalse;
import ec.edu.uce.hydrovolt.model.LecturaEmbalse;
import ec.edu.uce.hydrovolt.model.ReglaSemaforo;
import ec.edu.uce.hydrovolt.model.Usuario;
import ec.edu.uce.hydrovolt.model.enums.RolUsuario;
import ec.edu.uce.hydrovolt.repository.UsuarioRepository;
import ec.edu.uce.hydrovolt.service.AuditoriaService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.dao.DataIntegrityViolationException;
import ec.edu.uce.hydrovolt.repository.CurvaAlturaVolumenRepository;
import ec.edu.uce.hydrovolt.repository.EmbalseRepository;
import ec.edu.uce.hydrovolt.repository.LecturaEmbalseRepository;
import ec.edu.uce.hydrovolt.service.EmbalseService;
import ec.edu.uce.hydrovolt.service.SemaforoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.Locale;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

@Service
public class EmbalseServiceImpl implements EmbalseService {
    private static final Logger LOGGER =
            LoggerFactory.getLogger(EmbalseServiceImpl.class);
    private static final int ESCALA_VOLUMEN = 3;
    private static final int ESCALA_INTERMEDIA = 12;
    private static final int MAX_LECTURAS_CSV = 1000;
    private static final long MAX_TAMANO_CSV_BYTES = 1024L * 1024L;
    private static final BigDecimal FACTOR_PERDIDA_DIARIA =
            new BigDecimal("0.0864");
    private static final BigDecimal DIAS_RECUPERACION =
            new BigDecimal("999.00");
    private static final BigDecimal MAX_DIAS_RESERVA =
            new BigDecimal("9999.99");
    private static final BigDecimal MAX_CAUDAL =
            new BigDecimal("999999.99");
    private static final BigDecimal MAX_PERDIDA_DIARIA =
            new BigDecimal("9999.9999");
    private static final BigDecimal LLUVIA_PROVISIONAL =
            new BigDecimal("0.00");
    private static final String ENCABEZADO_CSV_ESPERADO =
            "fecha,cota_msnm,caudal_entrada_m3s,caudal_salida_m3s";

    private final EmbalseRepository embalseRepository;
    private final CurvaAlturaVolumenRepository curvaRepository;
    private final LecturaEmbalseRepository lecturaEmbalseRepository;
    private final SemaforoService semaforoService;
    private final UsuarioRepository usuarioRepository;
    private final AuditoriaService auditoriaService;

    public EmbalseServiceImpl(
            EmbalseRepository embalseRepository,
            CurvaAlturaVolumenRepository curvaRepository,
            LecturaEmbalseRepository lecturaEmbalseRepository,
            SemaforoService semaforoService,
            UsuarioRepository usuarioRepository,
            AuditoriaService auditoriaService) {
        this.embalseRepository = embalseRepository;
        this.curvaRepository = curvaRepository;
        this.lecturaEmbalseRepository = lecturaEmbalseRepository;
        this.semaforoService = semaforoService;
        this.usuarioRepository = usuarioRepository;
        this.auditoriaService = auditoriaService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Embalse> listarEmbalses() {
        return embalseRepository.findAll(
                Sort.by(Sort.Direction.ASC, "nombre"));
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal calcularAguaUtil(
            Integer embalseId, BigDecimal cotaMsnm) {

        Embalse embalse = buscarEmbalse(embalseId);
        return calcularAguaUtilInterno(embalse, cotaMsnm);
    }

    private BigDecimal calcularAguaUtilInterno(
            Embalse embalse, BigDecimal cotaMsnm) {

        validarCotaOperativa(embalse, cotaMsnm);

        List<CurvaAlturaVolumen> curva =
                curvaRepository.findByEmbalseIdOrderByCotaMsnmAsc(
                        embalse.getId());

        validarRangoCurva(curva, cotaMsnm);

        return interpolarVolumen(curva, cotaMsnm);
    }

    private Embalse buscarEmbalse(Integer embalseId) {
        if (embalseId == null || embalseId <= 0) {
            throw new BusinessValidationException(
                    "Debe seleccionar un embalse valido");
        }

        return embalseRepository.findById(embalseId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Embalse no encontrado: " + embalseId));
    }

    private void validarCotaOperativa(
            Embalse embalse, BigDecimal cotaMsnm) {

        if (cotaMsnm == null) {
            throw new BusinessValidationException(
                    "La cota del embalse es obligatoria");
        }

        if (cotaMsnm.compareTo(embalse.getCotaMinimaMsnm()) < 0
                || cotaMsnm.compareTo(embalse.getCotaMaximaMsnm()) > 0) {

            throw new BusinessValidationException(
                    "La cota de " + embalse.getNombre()
                            + " debe estar entre "
                            + embalse.getCotaMinimaMsnm()
                            + " y "
                            + embalse.getCotaMaximaMsnm()
                            + " m s. n. m.");
        }
    }

    private void validarRangoCurva(
            List<CurvaAlturaVolumen> curva,
            BigDecimal cotaMsnm) {

        if (curva.size() < 2) {
            throw new BusinessValidationException(
                    "La curva requiere al menos dos puntos");
        }

        BigDecimal minima = curva.getFirst().getCotaMsnm();
        BigDecimal maxima = curva.getLast().getCotaMsnm();

        if (cotaMsnm.compareTo(minima) < 0
                || cotaMsnm.compareTo(maxima) > 0) {
            throw new BusinessValidationException(
                    "La cota esta fuera de la curva altura-volumen");
        }
    }

    private BigDecimal interpolarVolumen(
            List<CurvaAlturaVolumen> curva,
            BigDecimal cotaMsnm) {

        for (int i = 0; i < curva.size(); i++) {
            CurvaAlturaVolumen actual = curva.get(i);

            if (cotaMsnm.compareTo(actual.getCotaMsnm()) == 0) {
                return actual.getVolumenHm3()
                        .setScale(ESCALA_VOLUMEN, RoundingMode.HALF_UP);
            }

            if (i > 0 && cotaMsnm.compareTo(actual.getCotaMsnm()) < 0) {
                return interpolarEntrePuntos(
                        curva.get(i - 1), actual, cotaMsnm);
            }
        }

        throw new BusinessValidationException(
                "No se encontraron puntos para interpolar la cota");
    }

    private BigDecimal interpolarEntrePuntos(
            CurvaAlturaVolumen inferior,
            CurvaAlturaVolumen superior,
            BigDecimal cotaMsnm) {

        BigDecimal diferenciaCotas = superior.getCotaMsnm()
                .subtract(inferior.getCotaMsnm());

        BigDecimal diferenciaVolumen = superior.getVolumenHm3()
                .subtract(inferior.getVolumenHm3());

        if (diferenciaCotas.signum() <= 0
                || diferenciaVolumen.signum() < 0) {
            throw new BusinessValidationException(
                    "La curva altura-volumen contiene puntos invalidos");
        }

        BigDecimal proporcion = cotaMsnm
                .subtract(inferior.getCotaMsnm())
                .divide(diferenciaCotas,
                        ESCALA_INTERMEDIA, RoundingMode.HALF_UP);

        return inferior.getVolumenHm3()
                .add(proporcion.multiply(diferenciaVolumen))
                .setScale(ESCALA_VOLUMEN, RoundingMode.HALF_UP);
    }

    BigDecimal calcularPerdidaDiaria(
            BigDecimal caudalEntrada,
            BigDecimal caudalSalida) {

        validarCaudal(caudalEntrada, "entrada");
        validarCaudal(caudalSalida, "salida");

        return caudalSalida.subtract(caudalEntrada)
                .multiply(FACTOR_PERDIDA_DIARIA);
    }

    BigDecimal calcularDiasReserva(
            BigDecimal aguaUtil,
            BigDecimal perdidaDiaria) {

        if (aguaUtil == null || aguaUtil.signum() < 0) {
            throw new BusinessValidationException(
                    "El volumen util debe ser mayor o igual a cero");
        }

        if (perdidaDiaria == null) {
            throw new BusinessValidationException(
                    "La perdida diaria es obligatoria");
        }

        if (perdidaDiaria.signum() <= 0) {
            return DIAS_RECUPERACION;
        }

        BigDecimal dias = aguaUtil.divide(
                perdidaDiaria, 2, RoundingMode.HALF_UP);

        if (dias.compareTo(MAX_DIAS_RESERVA) > 0) {
            throw new BusinessValidationException(
                    "Los dias de reserva superan el limite de almacenamiento");
        }

        return dias;
    }

    private void validarCaudal(
            BigDecimal caudal, String tipo) {

        if (caudal == null || caudal.signum() < 0) {
            throw new BusinessValidationException(
                    "El caudal de " + tipo
                            + " debe ser mayor o igual a cero");
        }

        if (caudal.stripTrailingZeros().scale() > 2
                || caudal.compareTo(MAX_CAUDAL) > 0) {
            throw new BusinessValidationException(
                    "El caudal de " + tipo
                            + " supera la precision permitida");
        }
    }

    @Override
    @Transactional
    public SemaforoResumenDto registrarLectura(
            LecturaEmbalseRequest request) {

        Usuario responsable = obtenerAdministradorActual();

        validarSolicitudLectura(request);

        Embalse embalse = buscarEmbalse(request.embalseId());

        return registrarLecturaInterna(responsable, embalse, request);
    }

    private SemaforoResumenDto registrarLecturaInterna(
            Usuario responsable,
            Embalse embalse,
            LecturaEmbalseRequest request) {

        validarSolicitudLectura(request);
        validarLecturaDuplicada(request);

        LecturaEmbalse lectura = construirLectura(embalse, request);

        LecturaEmbalse guardada = guardarLectura(lectura);

        auditoriaService.registrar(
                responsable.getId(),
                "CREAR",
                "LecturaEmbalse",
                guardada.getId(),
                "Registro de lectura de "
                        + embalse.getNombre()
                        + " del " + guardada.getFecha()
                        + ". Lluvia no disponible; valor provisional.");

        return construirResumen(guardada);
    }

    private void validarSolicitudLectura(
            LecturaEmbalseRequest request) {

        if (request == null) {
            throw new BusinessValidationException(
                    "Los datos de la lectura son obligatorios");
        }

        if (request.fecha() == null) {
            throw new BusinessValidationException(
                    "La fecha de lectura es obligatoria");
        }

        if (request.cotaMsnm() == null
                || request.cotaMsnm()
                        .stripTrailingZeros().scale() > 2) {

            throw new BusinessValidationException(
                    "La cota debe tener como maximo dos decimales");
        }

        validarCaudal(request.caudalEntradaM3s(), "entrada");
        validarCaudal(request.caudalSalidaM3s(), "salida");
    }

    private void validarLecturaDuplicada(
            LecturaEmbalseRequest request) {

        if (lecturaEmbalseRepository.existsByEmbalseIdAndFecha(
                request.embalseId(), request.fecha())) {

            throw new BusinessValidationException(
                    "Ya existe una lectura para este embalse y fecha");
        }
    }

    private LecturaEmbalse construirLectura(
            Embalse embalse,
            LecturaEmbalseRequest request) {

        BigDecimal aguaUtil = calcularAguaUtilInterno(
                embalse, request.cotaMsnm());

        BigDecimal perdida = calcularPerdidaDiaria(
                request.caudalEntradaM3s(),
                request.caudalSalidaM3s());

        BigDecimal perdidaAlmacenada = perdida.setScale(
                4, RoundingMode.HALF_UP);

        validarPrecisionPerdida(perdidaAlmacenada);

        BigDecimal dias = calcularDiasReserva(
                aguaUtil, perdida);

        ReglaSemaforo regla =
                semaforoService.clasificarPorDiasReserva(dias);

        LecturaEmbalse lectura = new LecturaEmbalse();

        lectura.setEmbalse(embalse);
        lectura.setRegla(regla);
        lectura.setFecha(request.fecha());
        lectura.setCotaMsnm(request.cotaMsnm());
        lectura.setCaudalEntradaM3s(request.caudalEntradaM3s());
        lectura.setCaudalSalidaM3s(request.caudalSalidaM3s());
        lectura.setAguaUtilHm3(aguaUtil);
        lectura.setPerdidaDiariaHm3(perdidaAlmacenada);
        lectura.setDiasReserva(dias);
        lectura.setColorSemaforo(regla.getColor());

        // Valor provisional hasta implementar Open-Meteo.
        lectura.setLluvia7dMm(LLUVIA_PROVISIONAL);
        lectura.setLluviaEstimada(true);

        return lectura;
    }

    private void validarPrecisionPerdida(
            BigDecimal perdida) {

        if (perdida.abs().compareTo(MAX_PERDIDA_DIARIA) > 0) {

            throw new BusinessValidationException(
                    "La perdida diaria supera el limite de almacenamiento");
        }
    }

    private LecturaEmbalse guardarLectura(
            LecturaEmbalse lectura) {

        try {
            return lecturaEmbalseRepository.saveAndFlush(lectura);
        } catch (DataIntegrityViolationException ex) {
            LOGGER.warn("Restriccion de integridad al guardar lectura de embalse", ex);
            throw new BusinessValidationException(
                    "No se pudo guardar la lectura por una restriccion de datos");
        }
    }

    private Usuario obtenerAdministradorActual() {

        Authentication autenticacion =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        if (autenticacion == null
                || !autenticacion.isAuthenticated()) {

            throw new AccessDeniedException(
                    "Debe iniciar sesion como administrador");
        }

        Usuario usuario = usuarioRepository
                .findByUsername(autenticacion.getName())
                .orElseThrow(() -> new AccessDeniedException(
                        "Usuario no autorizado"));

        if (!usuario.isActivo()
                || usuario.getRol() != RolUsuario.ADMIN) {

            throw new AccessDeniedException(
                    "Solo el administrador puede registrar lecturas");
        }

        return usuario;
    }

    private SemaforoResumenDto construirResumen(
            LecturaEmbalse lectura) {

        ReglaSemaforo regla = lectura.getRegla();

        String mensaje = lectura.getCaudalEntradaM3s()
                .compareTo(lectura.getCaudalSalidaM3s()) >= 0
                ? "Embalse en recuperacion (999 dias)"
                : "Clasificacion preliminar por dias de reserva";

        return new SemaforoResumenDto(
                lectura.getEmbalse().getId(),
                lectura.getEmbalse().getNombre(),
                lectura.getFecha(),
                lectura.getCotaMsnm(),
                lectura.getAguaUtilHm3(),
                lectura.getPerdidaDiariaHm3(),
                lectura.getDiasReserva(),
                lectura.getLluvia7dMm(),
                lectura.isLluviaEstimada(),
                "No disponible - Sprint 2",
                lectura.getColorSemaforo(),
                regla.getHorasCorteMin(),
                regla.getHorasCorteMax(),
                mensaje);
    }

    @Override
    @Transactional
    public List<SemaforoResumenDto> importarCsv(
            Integer embalseId, MultipartFile archivoCsv) {

        Usuario responsable = obtenerAdministradorActual();
        Embalse embalse = buscarEmbalse(embalseId);
        validarArchivoCsv(archivoCsv);

        List<LecturaEmbalseRequest> solicitudes =
                leerSolicitudesCsv(embalseId, archivoCsv);

        List<SemaforoResumenDto> resultados = new ArrayList<>();

        for (LecturaEmbalseRequest solicitud : solicitudes) {
            resultados.add(
                    registrarLecturaInterna(responsable, embalse, solicitud));
        }

        return List.copyOf(resultados);
    }

    private void validarArchivoCsv(MultipartFile archivo) {

        if (archivo == null || archivo.isEmpty()) {
            throw new BusinessValidationException(
                    "Debe seleccionar un archivo CSV con datos");
        }

        String nombre = archivo.getOriginalFilename();

        if (nombre == null
                || !nombre.toLowerCase(Locale.ROOT).endsWith(".csv")) {

            throw new BusinessValidationException(
                    "El archivo debe tener extension CSV");
        }

        if (archivo.getSize() > MAX_TAMANO_CSV_BYTES) {
            throw new BusinessValidationException(
                    "El archivo CSV no debe superar 1 MB");
        }
    }

    private List<LecturaEmbalseRequest> leerSolicitudesCsv(
            Integer embalseId, MultipartFile archivo) {

        List<LecturaEmbalseRequest> solicitudes = new ArrayList<>();
        Set<LocalDate> fechas = new HashSet<>();

        try (BufferedReader lector = new BufferedReader(
                new InputStreamReader(
                        archivo.getInputStream(),
                        StandardCharsets.UTF_8.newDecoder()))) {

            validarEncabezadoCsv(lector.readLine());

            String linea;
            int numeroLinea = 1;

            while ((linea = lector.readLine()) != null) {
                numeroLinea++;

                if (linea.isBlank()) {
                    continue;
                }

                if (solicitudes.size() >= MAX_LECTURAS_CSV) {
                    throw new BusinessValidationException(
                            "El CSV admite un maximo de 1000 lecturas");
                }

                LecturaEmbalseRequest solicitud =
                        convertirFilaCsv(
                                embalseId, linea, numeroLinea);

                if (!fechas.add(solicitud.fecha())) {
                    throw new BusinessValidationException(
                            "Fecha duplicada en la linea "
                                    + numeroLinea);
                }

                solicitudes.add(solicitud);
            }

        } catch (IOException ex) {
            LOGGER.warn("Error al leer el archivo CSV en formato UTF-8", ex);
            throw new BusinessValidationException(
                    "No se pudo leer el archivo CSV en formato UTF-8");
        }

        if (solicitudes.isEmpty()) {
            throw new BusinessValidationException(
                    "El archivo CSV no contiene lecturas");
        }

        return solicitudes;
    }

    private void validarEncabezadoCsv(String encabezado) {

        if (encabezado == null) {
            throw new BusinessValidationException(
                    "El archivo CSV esta vacio");
        }

        String normalizado = encabezado
                .replace("\uFEFF", "")
                .trim();

        if (!ENCABEZADO_CSV_ESPERADO.equals(normalizado)) {
            throw new BusinessValidationException(
                    "Encabezado CSV incorrecto. Se esperaba: "
                            + ENCABEZADO_CSV_ESPERADO);
        }
    }

    private LecturaEmbalseRequest convertirFilaCsv(
            Integer embalseId, String linea, int numeroLinea) {

        String[] columnas = linea.split(",", -1);

        if (columnas.length != 4) {
            throw new BusinessValidationException(
                    "La linea " + numeroLinea
                            + " debe contener cuatro columnas");
        }

        try {
            return new LecturaEmbalseRequest(
                    embalseId,
                    LocalDate.parse(columnas[0].trim()),
                    new BigDecimal(columnas[1].trim()),
                    new BigDecimal(columnas[2].trim()),
                    new BigDecimal(columnas[3].trim()));

        } catch (DateTimeParseException | NumberFormatException ex) {
            LOGGER.debug("Dato invalido en linea {} del CSV", numeroLinea, ex);
            throw new BusinessValidationException(
                    "Fecha o valor numerico invalido en la linea "
                            + numeroLinea);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Page<LecturaEmbalse> listarLecturas(
            Integer embalseId, Pageable pageable) {

        buscarEmbalse(embalseId);

        return lecturaEmbalseRepository
                .findByEmbalseIdOrderByFechaDesc(
                        embalseId, pageable);
    }
}
