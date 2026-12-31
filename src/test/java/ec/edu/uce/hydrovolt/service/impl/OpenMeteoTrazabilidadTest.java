package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.embalse.PronosticoLluviaDto;
import ec.edu.uce.hydrovolt.model.Embalse;
import ec.edu.uce.hydrovolt.model.LecturaClimatica;
import ec.edu.uce.hydrovolt.model.enums.OrigenClimatico;
import ec.edu.uce.hydrovolt.repository.EmbalseRepository;
import ec.edu.uce.hydrovolt.repository.LecturaClimaticaRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;
import static org.hamcrest.Matchers.startsWith;

class OpenMeteoTrazabilidadTest {

    private static final Integer EMBALSE_ID = 1;

    private static final String URL =
            "https://api.open-meteo.com/v1/forecast";

    private static final ZoneId ZONA =
            ZoneId.of("America/Guayaquil");

    private EmbalseRepository embalseRepository;
    private LecturaClimaticaRepository lecturaRepository;
    private MockRestServiceServer servidor;
    private OpenMeteoClientImpl cliente;
    private Embalse embalse;
    private LocalDateTime referencia;

    @BeforeEach
    void preparar() {

        embalseRepository = mock(EmbalseRepository.class);

        lecturaRepository =
                mock(LecturaClimaticaRepository.class);

        RestClient.Builder builder =
                RestClient.builder().baseUrl(URL);

        servidor =
                MockRestServiceServer.bindTo(builder).build();

        cliente = new OpenMeteoClientImpl(
                builder.build(),
                embalseRepository,
                lecturaRepository
        );

        embalse = new Embalse();
        embalse.setId(EMBALSE_ID);
        embalse.setNombre("Mazar");
        embalse.setLatitud(new BigDecimal("-2.59640"));
        embalse.setLongitud(new BigDecimal("-78.62470"));

        referencia = LocalDateTime.now(ZONA);

        when(embalseRepository.findById(EMBALSE_ID))
                .thenReturn(Optional.of(embalse));
    }

    @Test
    void cpTr01PronosticoDirectoConFechaOrigen() {

        String respuesta = """
                {
                  "daily": {
                    "time": [
                      "2026-12-30",
                      "2026-12-31",
                      "2027-01-01",
                      "2027-01-02",
                      "2027-01-03",
                      "2027-01-04",
                      "2027-01-05"
                    ],
                    "precipitation_sum": [
                      10, 10, 10, 10, 10, 10, 10
                    ]
                  }
                }
                """;

        servidor.expect(requestTo(startsWith(URL)))
                .andRespond(withSuccess(
                        respuesta,
                        MediaType.APPLICATION_JSON
                ));

        PronosticoLluviaDto resultado =
                cliente.consultarPronostico7Dias(EMBALSE_ID);

        LecturaClimatica guardada = capturarLectura();

        assertEquals(
                new BigDecimal("70.00"),
                resultado.lluvia7dMm()
        );

        assertFalse(resultado.estimada());

        assertEquals(
                OrigenClimatico.OPEN_METEO,
                guardada.getOrigen()
        );

        assertNotNull(guardada.getFechaHora());

        assertEquals(
                guardada.getFechaHora(),
                guardada.getFechaOrigenMasAntigua()
        );

        servidor.verify();

        mostrarResultado("CP-TR01", guardada);
    }

    @Test
    void cpTr02RespaldoConCincoPronosticos() {

        LocalDateTime antigua =
                referencia.minusHours(10);

        LecturaClimatica guardada = ejecutarRespaldo(
                List.of(
                        crearLectura("100", referencia.minusHours(1)),
                        crearLectura("80", referencia.minusHours(2)),
                        crearLectura("60", referencia.minusHours(3)),
                        crearLectura("40", referencia.minusHours(4)),
                        crearLectura("20", antigua)
                ),
                "60.00"
        );

        assertEquals(
                antigua,
                guardada.getFechaOrigenMasAntigua()
        );

        mostrarResultado("CP-TR02", guardada);
    }

    @Test
    void cpTr03RespaldoConUnPronostico() {

        LocalDateTime fecha =
                referencia.minusHours(3);

        LecturaClimatica guardada = ejecutarRespaldo(
                List.of(crearLectura("77.50", fecha)),
                "77.50"
        );

        assertEquals(
                fecha,
                guardada.getFechaOrigenMasAntigua()
        );

        mostrarResultado("CP-TR03", guardada);
    }

    @Test
    void cpTr04HistorialDesordenado() {

        LocalDateTime antigua =
                referencia.minusHours(12);

        LecturaClimatica guardada = ejecutarRespaldo(
                List.of(
                        crearLectura("30", referencia.minusHours(2)),
                        crearLectura("60", antigua),
                        crearLectura("90", referencia.minusHours(5))
                ),
                "60.00"
        );

        assertEquals(
                antigua,
                guardada.getFechaOrigenMasAntigua()
        );

        mostrarResultado("CP-TR04", guardada);
    }

    @Test
    void cpTr05FuenteSinFechaOrigen() {

        LecturaClimatica incompleta = crearLectura(
                "40",
                referencia.minusHours(2)
        );

        incompleta.setFechaOrigenMasAntigua(null);

        LecturaClimatica guardada = ejecutarRespaldo(
                List.of(
                        crearLectura("20", referencia.minusHours(5)),
                        incompleta
                ),
                "30.00"
        );

        assertNull(guardada.getFechaOrigenMasAntigua());

        mostrarResultado("CP-TR05", guardada);
    }

    @Test
    void cpTr06FuenteSinFechaRegistro() {

        LecturaClimatica incompleta = crearLectura(
                "50",
                referencia.minusHours(2)
        );

        incompleta.setFechaHora(null);

        LecturaClimatica guardada = ejecutarRespaldo(
                List.of(incompleta),
                "50.00"
        );

        assertNull(guardada.getFechaOrigenMasAntigua());

        mostrarResultado("CP-TR06", guardada);
    }

    @Test
    void cpTr07FechasInconsistentes() {

        LecturaClimatica inconsistente = crearLectura(
                "60",
                referencia.minusHours(2)
        );

        inconsistente.setFechaOrigenMasAntigua(
                referencia.minusHours(3)
        );

        LecturaClimatica guardada = ejecutarRespaldo(
                List.of(inconsistente),
                "60.00"
        );

        assertNull(guardada.getFechaOrigenMasAntigua());

        mostrarResultado("CP-TR07", guardada);
    }

    @Test
    void cpTr08FuenteConFechaFutura() {

        LecturaClimatica guardada = ejecutarRespaldo(
                List.of(
                        crearLectura("20", referencia.minusHours(5)),
                        crearLectura("40", referencia.plusDays(1))
                ),
                "30.00"
        );

        assertNull(guardada.getFechaOrigenMasAntigua());

        mostrarResultado("CP-TR08", guardada);
    }

    @Test
    void cpTr09SinHistorial() {

        simularFallaApi();

        when(lecturaRepository
                .findTop5ByEmbalseIdAndOrigenOrderByFechaHoraDescIdDesc(
                        EMBALSE_ID,
                        OrigenClimatico.OPEN_METEO
                ))
                .thenReturn(List.of());

        PronosticoLluviaDto resultado =
                cliente.consultarPronostico7Dias(EMBALSE_ID);

        LecturaClimatica guardada = capturarLectura();

        assertEquals(
                new BigDecimal("0.00"),
                resultado.lluvia7dMm()
        );

        assertTrue(resultado.estimada());

        assertEquals(
                "NO DISPONIBLE",
                resultado.tendencia()
        );

        assertEquals(
                OrigenClimatico.SIN_HISTORIAL,
                guardada.getOrigen()
        );

        assertNull(guardada.getFechaOrigenMasAntigua());

        servidor.verify();

        mostrarResultado("CP-TR09", guardada);
    }

    @Test
    void cpTr10ConservacionAntiguedadOriginal() {

        LocalDateTime antigua =
                referencia.minusHours(48);

        LecturaClimatica guardada = ejecutarRespaldo(
                List.of(
                        crearLectura("40", referencia.minusHours(1)),
                        crearLectura("80", antigua)
                ),
                "60.00"
        );

        assertEquals(
                antigua,
                guardada.getFechaOrigenMasAntigua()
        );

        assertTrue(
                guardada.getFechaHora().isAfter(
                        guardada.getFechaOrigenMasAntigua()
                )
        );

        assertTrue(
                java.time.Duration.between(
                        guardada.getFechaOrigenMasAntigua(),
                        guardada.getFechaHora()
                ).toHours() >= 48
        );

        mostrarResultado("CP-TR10", guardada);
    }

    private LecturaClimatica ejecutarRespaldo(
            List<LecturaClimatica> historial,
            String promedioEsperado) {

        simularFallaApi();

        when(lecturaRepository
                .findTop5ByEmbalseIdAndOrigenOrderByFechaHoraDescIdDesc(
                        EMBALSE_ID,
                        OrigenClimatico.OPEN_METEO
                ))
                .thenReturn(historial);

        PronosticoLluviaDto resultado =
                cliente.consultarPronostico7Dias(EMBALSE_ID);

        LecturaClimatica guardada = capturarLectura();

        assertEquals(
                new BigDecimal(promedioEsperado),
                resultado.lluvia7dMm()
        );

        assertEquals(
                resultado.lluvia7dMm(),
                guardada.getLluvia7dMm()
        );

        assertTrue(resultado.estimada());

        assertTrue(guardada.isEstimada());

        assertEquals(
                "ESTIMADO",
                resultado.tendencia()
        );

        assertEquals(
                OrigenClimatico.RESPALDO_HISTORICO,
                guardada.getOrigen()
        );

        assertNotNull(guardada.getFechaHora());

        servidor.verify();

        return guardada;
    }

    private void simularFallaApi() {

        servidor.expect(requestTo(startsWith(URL)))
                .andRespond(
                        withStatus(HttpStatus.SERVICE_UNAVAILABLE)
                );
    }

    private LecturaClimatica crearLectura(
            String lluvia,
            LocalDateTime fecha) {

        LecturaClimatica lectura =
                new LecturaClimatica();

        lectura.setEmbalse(embalse);

        lectura.setLluvia7dMm(
                new BigDecimal(lluvia)
        );

        lectura.setFechaHora(fecha);
        lectura.setFechaOrigenMasAntigua(fecha);
        lectura.setEstimada(false);
        lectura.setOrigen(OrigenClimatico.OPEN_METEO);

        return lectura;
    }

    private LecturaClimatica capturarLectura() {

        ArgumentCaptor<LecturaClimatica> captor =
                ArgumentCaptor.forClass(LecturaClimatica.class);

        verify(lecturaRepository, times(1))
                .save(captor.capture());

        return captor.getValue();
    }

    private void mostrarResultado(
            String caso,
            LecturaClimatica lectura) {

        System.out.println("\n===== " + caso + " =====");

        System.out.println(
                "Lluvia: " + lectura.getLluvia7dMm() + " mm"
        );

        System.out.println(
                "Origen: " + lectura.getOrigen()
        );

        System.out.println(
                "Fecha de registro: " + lectura.getFechaHora()
        );

        System.out.println(
                "Fecha de origen: "
                        + lectura.getFechaOrigenMasAntigua()
        );
    }
}
