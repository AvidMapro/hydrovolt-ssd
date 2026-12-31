package ec.edu.uce.hydrovolt.service.impl;

import com.sun.net.httpserver.HttpServer;

import ec.edu.uce.hydrovolt.config.RestClientConfig;
import ec.edu.uce.hydrovolt.dto.embalse.PronosticoLluviaDto;
import ec.edu.uce.hydrovolt.model.Embalse;
import ec.edu.uce.hydrovolt.model.LecturaClimatica;
import ec.edu.uce.hydrovolt.model.enums.OrigenClimatico;
import ec.edu.uce.hydrovolt.repository.EmbalseRepository;
import ec.edu.uce.hydrovolt.repository.LecturaClimaticaRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OpenMeteoConectividadTest {

    private EmbalseRepository embalseRepository;
    private LecturaClimaticaRepository repositorio;

    private static final String JSON_VALIDO = """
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

    @BeforeEach
    void preparar() {

        embalseRepository = mock(EmbalseRepository.class);
        repositorio = mock(LecturaClimaticaRepository.class);

        Embalse embalse = new Embalse();

        embalse.setId(1);
        embalse.setNombre("Mazar");
        embalse.setLatitud(new BigDecimal("-2.59640"));
        embalse.setLongitud(new BigDecimal("-78.62470"));

        when(embalseRepository.findById(1))
                .thenReturn(Optional.of(embalse));
    }

    @Test
    void debeUsarHistorialSinConexion()
            throws Exception {

        prepararHistorial();

        OpenMeteoClientImpl cliente =
                crearCliente(obtenerPuertoCerrado());

        PronosticoLluviaDto resultado =
                consultar(cliente, "CP-PC01: SIN CONEXION CON HISTORIAL");

        assertEquals(
                new BigDecimal("62.30"),
                resultado.lluvia7dMm()
        );

        assertTrue(resultado.estimada());
        assertEquals("ESTIMADO", resultado.tendencia());

        verificarGuardado(
                OrigenClimatico.RESPALDO_HISTORICO,
                "62.30",
                true
        );
    }

    @Test
    void debeIndicarSinDatosCuandoNoHayHistorial()
            throws Exception {

        when(repositorio
                .findTop5ByEmbalseIdAndOrigenOrderByFechaHoraDescIdDesc(
                        1, OrigenClimatico.OPEN_METEO))
                .thenReturn(List.of());

        OpenMeteoClientImpl cliente =
                crearCliente(obtenerPuertoCerrado());

        PronosticoLluviaDto resultado =
                consultar(cliente, "CP-PC02: SIN CONEXION NI HISTORIAL");

        assertEquals(
                new BigDecimal("0.00"),
                resultado.lluvia7dMm()
        );

        assertTrue(resultado.estimada());

        assertEquals(
                "NO DISPONIBLE",
                resultado.tendencia()
        );

        verificarGuardado(
                OrigenClimatico.SIN_HISTORIAL,
                "0.00",
                true
        );
    }

    @Test
    void debeRecuperarseCuandoRegresaConexion()
            throws Exception {

        prepararHistorial();

        int puerto = obtenerPuertoCerrado();

        OpenMeteoClientImpl cliente =
                crearCliente(puerto);

        PronosticoLluviaDto respaldo =
                consultar(cliente, "CP-PC03: CONEXION INTERRUMPIDA");

        assertTrue(respaldo.estimada());

        assertEquals(
                new BigDecimal("62.30"),
                respaldo.lluvia7dMm()
        );

        assertEquals("ESTIMADO", respaldo.tendencia());

        HttpServer servidor = HttpServer.create(
                new InetSocketAddress("127.0.0.1", puerto),
                0
        );

        servidor.createContext("/forecast", intercambio -> {

            try {

                byte[] respuesta = JSON_VALIDO.getBytes(
                        StandardCharsets.UTF_8
                );

                intercambio.getResponseHeaders().set(
                        "Content-Type", "application/json"
                );

                intercambio.sendResponseHeaders(
                        200, respuesta.length
                );

                intercambio.getResponseBody().write(respuesta);

            } finally {

                intercambio.close();
            }
        });

        servidor.start();

        try {

            PronosticoLluviaDto recuperado =
                    consultar(cliente, "CP-PC03: CONEXION RESTABLECIDA");

            assertEquals(
                    new BigDecimal("70.00"),
                    recuperado.lluvia7dMm()
            );

            assertFalse(recuperado.estimada());

            assertEquals(
                    "EN VIVO",
                    recuperado.tendencia()
            );

            ArgumentCaptor<LecturaClimatica> captor =
                    ArgumentCaptor.forClass(
                            LecturaClimatica.class
                    );

            verify(repositorio, times(2))
                    .save(captor.capture());

            List<LecturaClimatica> registros =
                    captor.getAllValues();

            assertEquals(
                    OrigenClimatico.RESPALDO_HISTORICO,
                    registros.get(0).getOrigen()
            );

            assertEquals(
                    OrigenClimatico.OPEN_METEO,
                    registros.get(1).getOrigen()
            );

            assertTrue(registros.get(0).isEstimada());
            assertFalse(registros.get(1).isEstimada());

            assertEquals(
                    new BigDecimal("62.30"),
                    registros.get(0).getLluvia7dMm()
            );

            assertEquals(
                    new BigDecimal("70.00"),
                    registros.get(1).getLluvia7dMm()
            );

            System.out.println(
                    "Recuperacion automatica: CORRECTA"
            );

        } finally {

            servidor.stop(0);
        }
    }

    private int obtenerPuertoCerrado()
            throws Exception {

        HttpServer servidor = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0),
                0
        );

        servidor.start();

        int puerto = servidor.getAddress().getPort();

        servidor.stop(0);

        return puerto;
    }

    private OpenMeteoClientImpl crearCliente(int puerto) {

        String url = "http://127.0.0.1:"
                + puerto
                + "/forecast";

        RestClient clienteHttp = new RestClientConfig()
                .openMeteoRestClient(url, 3000);

        return new OpenMeteoClientImpl(
                clienteHttp,
                embalseRepository,
                repositorio
        );
    }

    private void prepararHistorial() {

        when(repositorio
                .findTop5ByEmbalseIdAndOrigenOrderByFechaHoraDescIdDesc(
                        1, OrigenClimatico.OPEN_METEO))
                .thenReturn(List.of(
                        crearLectura("77.50"),
                        crearLectura("47.10")
                ));
    }

    private LecturaClimatica crearLectura(String lluvia) {

        LecturaClimatica lectura = new LecturaClimatica();

        lectura.setLluvia7dMm(new BigDecimal(lluvia));
        lectura.setOrigen(OrigenClimatico.OPEN_METEO);
        lectura.setEstimada(false);

        return lectura;
    }

    private PronosticoLluviaDto consultar(
            OpenMeteoClientImpl cliente,
            String escenario) {

        long inicio = System.nanoTime();

        PronosticoLluviaDto resultado =
                cliente.consultarPronostico7Dias(1);

        long duracionMs = TimeUnit.NANOSECONDS.toMillis(
                System.nanoTime() - inicio
        );

        System.out.println("\n===== " + escenario + " =====");
        System.out.println("Duracion: " + duracionMs + " ms");
        System.out.println("Lluvia: " + resultado.lluvia7dMm());
        System.out.println("Estimada: " + resultado.estimada());
        System.out.println("Estado: " + resultado.tendencia());

        return resultado;
    }

    private void verificarGuardado(
            OrigenClimatico origen,
            String lluvia,
            boolean estimada) {

        ArgumentCaptor<LecturaClimatica> captor =
                ArgumentCaptor.forClass(
                        LecturaClimatica.class
                );

        verify(repositorio).save(captor.capture());

        LecturaClimatica guardada = captor.getValue();

        assertEquals(origen, guardada.getOrigen());

        assertEquals(
                new BigDecimal(lluvia),
                guardada.getLluvia7dMm()
        );

        assertEquals(estimada, guardada.isEstimada());
        assertNotNull(guardada.getFechaHora());

        System.out.println("Origen: " + guardada.getOrigen());
    }
}