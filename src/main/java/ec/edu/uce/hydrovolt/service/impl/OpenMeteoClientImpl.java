package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.embalse.OpenMeteoResponse;
import ec.edu.uce.hydrovolt.dto.embalse.PronosticoLluviaDto;
import ec.edu.uce.hydrovolt.model.Embalse;
import ec.edu.uce.hydrovolt.model.LecturaClimatica;
import ec.edu.uce.hydrovolt.model.enums.OrigenClimatico;
import ec.edu.uce.hydrovolt.repository.LecturaClimaticaRepository;
import ec.edu.uce.hydrovolt.repository.EmbalseRepository;
import ec.edu.uce.hydrovolt.service.OpenMeteoClient;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
public class OpenMeteoClientImpl implements OpenMeteoClient {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(OpenMeteoClientImpl.class);

    private static final int DIAS_PRONOSTICO = 7;
    private static final int ESCALA_DECIMAL = 2;
    private static final String ZONA_HORARIA = "America/Guayaquil";
    private static final String PRECIPITACION = "precipitation_sum";
    private static final String ESTADO_EN_VIVO = "EN VIVO";
    private static final String ESTADO_ESTIMADO = "ESTIMADO";
    private static final String ESTADO_NO_DISPONIBLE = "NO DISPONIBLE";

    private static final BigDecimal LLUVIA_NO_DISPONIBLE =
            new BigDecimal("0.00");

    @Value("${hydrovolt.openmeteo.timeout-ms:3000}")
    private int timeoutMs = 3000;

    private final RestClient openMeteoRestClient;
    private final EmbalseRepository embalseRepository;
    private final LecturaClimaticaRepository lecturaClimaticaRepository;

    public OpenMeteoClientImpl(
            @Qualifier("openMeteoRestClient") RestClient openMeteoRestClient,
            EmbalseRepository embalseRepository,
            LecturaClimaticaRepository lecturaClimaticaRepository) {

        this.openMeteoRestClient = openMeteoRestClient;
        this.embalseRepository = embalseRepository;
        this.lecturaClimaticaRepository = lecturaClimaticaRepository;
    }

    // Consulta principal del pronostico climatico.
    @Override
    public PronosticoLluviaDto consultarPronostico7Dias(
            Integer embalseId) {

        Embalse embalse = embalseRepository.findById(embalseId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Embalse no encontrado: " + embalseId));

        BigDecimal lluviaAcumulada;

        try {
            OpenMeteoResponse respuesta =
                    EjecutorConsultaClimatica.ejecutar(
                            () -> consultarApi(embalse),
                            timeoutMs
                    );

            List<BigDecimal> precipitaciones =
                    validarRespuesta(respuesta);

            lluviaAcumulada =
                    calcularLluviaAcumulada(precipitaciones);

        } catch (RestClientException | PronosticoInvalidoException ex) {

            LOGGER.warn(
                    "Open-Meteo no disponible para embalse {}: {}",
                    embalseId,
                    ex.getClass().getSimpleName()
            );

            return obtenerRespaldo(embalse);
        }

        guardarPronostico(
                embalse,
                lluviaAcumulada,
                OrigenClimatico.OPEN_METEO
        );

        return new PronosticoLluviaDto(
                lluviaAcumulada,
                false,
                ESTADO_EN_VIVO
        );
    }

    // Recupera hasta cinco pronosticos exitosos del mismo embalse.
    private PronosticoLluviaDto obtenerRespaldo(Embalse embalse) {

        List<LecturaClimatica> historial =
                lecturaClimaticaRepository
                        .findTop5ByEmbalseIdAndOrigenOrderByFechaHoraDescIdDesc(
                                embalse.getId(),
                                OrigenClimatico.OPEN_METEO
                        );

        if (historial.isEmpty()) {

            guardarPronostico(
                    embalse,
                    LLUVIA_NO_DISPONIBLE,
                    OrigenClimatico.SIN_HISTORIAL
            );

            return new PronosticoLluviaDto(
                    LLUVIA_NO_DISPONIBLE,
                    true,
                    ESTADO_NO_DISPONIBLE
            );
        }

        BigDecimal promedio = historial.stream()
                .map(LecturaClimatica::getLluvia7dMm)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(
                        BigDecimal.valueOf(historial.size()),
                        ESCALA_DECIMAL,
                        RoundingMode.HALF_UP
                );

        guardarPronostico(
                embalse,
                promedio,
                OrigenClimatico.RESPALDO_HISTORICO,
                calcularFechaOrigenMasAntigua(historial)
        );

        return new PronosticoLluviaDto(
                promedio,
                true,
                ESTADO_ESTIMADO
        );
    }

    // Almacena el pronostico conservando su origen.
    private void guardarPronostico(
            Embalse embalse,
            BigDecimal lluviaAcumulada,
            OrigenClimatico origen) {

        guardarPronostico(
                embalse,
                lluviaAcumulada,
                origen,
                null
        );
    }

    private void guardarPronostico(
            Embalse embalse,
            BigDecimal lluviaAcumulada,
            OrigenClimatico origen,
            LocalDateTime fechaOrigenMasAntigua) {

        LecturaClimatica lectura = new LecturaClimatica();

        lectura.setEmbalse(embalse);

        LocalDateTime fechaRegistro =
                LocalDateTime.now(ZoneId.of(ZONA_HORARIA));

        lectura.setFechaHora(fechaRegistro);

        if (origen == OrigenClimatico.OPEN_METEO) {

            lectura.setFechaOrigenMasAntigua(fechaRegistro);

        } else if (origen == OrigenClimatico.RESPALDO_HISTORICO
                && fechaOrigenMasAntigua != null
                && !fechaOrigenMasAntigua.isAfter(fechaRegistro)) {

            lectura.setFechaOrigenMasAntigua(fechaOrigenMasAntigua);

        } else {

            lectura.setFechaOrigenMasAntigua(null);
        }

        lectura.setLluvia7dMm(lluviaAcumulada);
        lectura.setEstimada(origen != OrigenClimatico.OPEN_METEO);
        lectura.setOrigen(origen);

        lecturaClimaticaRepository.save(lectura);
    }

    // Construye y ejecuta la solicitud HTTPS.
    private OpenMeteoResponse consultarApi(Embalse embalse) {

        return openMeteoRestClient.get()
                .uri(uriBuilder -> uriBuilder
                        .queryParam("latitude", embalse.getLatitud())
                        .queryParam("longitude", embalse.getLongitud())
                        .queryParam("daily", PRECIPITACION)
                        .queryParam("forecast_days", DIAS_PRONOSTICO)
                        .queryParam("timezone", ZONA_HORARIA)
                        .build())
                .retrieve()
                .body(OpenMeteoResponse.class);
    }

    // Comprueba que la respuesta contenga siete dias validos.
    private List<BigDecimal> validarRespuesta(
            OpenMeteoResponse respuesta) {

        if (respuesta == null || respuesta.daily() == null) {
            throw new PronosticoInvalidoException(
                    "Open-Meteo devolvio una respuesta vacia");
        }

        List<BigDecimal> precipitaciones =
                respuesta.daily().precipitationSum();

        List<String> fechas = respuesta.daily().time();

        if (precipitaciones == null
                || precipitaciones.size() != DIAS_PRONOSTICO
                || fechas == null
                || fechas.size() != DIAS_PRONOSTICO) {

            throw new PronosticoInvalidoException(
                    "El pronostico no contiene siete dias completos");
        }

        if (precipitaciones.stream()
                .anyMatch(this::precipitacionInvalida)) {

            throw new PronosticoInvalidoException(
                    "El pronostico contiene precipitaciones invalidas");
        }

        return precipitaciones;
    }

    // Identifica exclusivamente errores del pronostico recibido.
    private static class PronosticoInvalidoException
            extends RuntimeException {

        private static final long serialVersionUID = 1L;

        PronosticoInvalidoException(String mensaje) {
            super(mensaje);
        }
    }

    // Rechaza valores nulos o negativos.
    private boolean precipitacionInvalida(BigDecimal valor) {
        return valor == null || valor.signum() < 0;
    }

    // Suma las precipitaciones y aplica dos decimales.
    private BigDecimal calcularLluviaAcumulada(
            List<BigDecimal> precipitaciones) {

        return precipitaciones.stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(ESCALA_DECIMAL, RoundingMode.HALF_UP);
    }

    private LocalDateTime calcularFechaOrigenMasAntigua(
            List<LecturaClimatica> historial) {

        LocalDateTime fechaMasAntigua = null;

        LocalDateTime fechaReferencia =
                LocalDateTime.now(ZoneId.of(ZONA_HORARIA));

        for (LecturaClimatica lectura : historial) {

            LocalDateTime fechaOrigen =
                    lectura.getFechaOrigenMasAntigua();

            LocalDateTime fechaRegistro =
                    lectura.getFechaHora();

            if (fechaOrigen == null
                    || fechaRegistro == null
                    || !fechaOrigen.equals(fechaRegistro)
                    || fechaOrigen.isAfter(fechaReferencia)) {

                return null;
            }

            if (fechaMasAntigua == null
                    || fechaOrigen.isBefore(fechaMasAntigua)) {

                fechaMasAntigua = fechaOrigen;
            }
        }

        return fechaMasAntigua;
    }

}
