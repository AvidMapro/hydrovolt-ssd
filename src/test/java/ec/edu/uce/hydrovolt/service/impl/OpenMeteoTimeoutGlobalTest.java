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

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OpenMeteoTimeoutGlobalTest {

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

        when(repositorio
                .findTop5ByEmbalseIdAndOrigenOrderByFechaHoraDescIdDesc(
                        1, OrigenClimatico.OPEN_METEO))
                .thenReturn(List.of(
                        crearLectura("77.50"),
                        crearLectura("47.10")
                ));
    }

    @Test
    void debeLimitarRespuestaPorFragmentos()
            throws Exception {

        AtomicInteger solicitudes = new AtomicInteger();

        HttpServer servidor = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0),
                0
        );

        servidor.createContext("/forecast", intercambio -> {

            solicitudes.incrementAndGet();

            try {

                intercambio.getResponseHeaders().set(
                        "Content-Type", "application/json"
                );

                intercambio.sendResponseHeaders(200, 0);

                var salida = intercambio.getResponseBody();

                int corte1 = JSON_VALIDO.length() / 3;
                int corte2 = corte1 * 2;

                salida.write(
                        JSON_VALIDO.substring(0, corte1)
                                .getBytes(StandardCharsets.UTF_8)
                );

                salida.flush();

                Thread.sleep(2000);

                salida.write(
                        JSON_VALIDO.substring(corte1, corte2)
                                .getBytes(StandardCharsets.UTF_8)
                );

                salida.flush();

                Thread.sleep(2000);

                salida.write(
                        JSON_VALIDO.substring(corte2)
                                .getBytes(StandardCharsets.UTF_8)
                );

                salida.flush();

            } catch (InterruptedException ex) {

                Thread.currentThread().interrupt();

            } catch (IOException ex) {

                // El cliente puede cerrar la conexion por timeout.

            } finally {

                intercambio.close();
            }
        });

        servidor.start();

        try {

            OpenMeteoClientImpl cliente =
                    crearCliente(servidor);

            long inicio = System.nanoTime();

            PronosticoLluviaDto resultado =
                    cliente.consultarPronostico7Dias(1);

            long duracionMs = TimeUnit.NANOSECONDS.toMillis(
                    System.nanoTime() - inicio
            );

            System.out.println(
                    "\n===== CP-TG01: TIMEOUT GLOBAL ====="
            );

            System.out.println("Respuesta completa: 4000 ms");
            System.out.println("Timeout configurado: 3000 ms");
            System.out.println("Duracion observada: "
                    + duracionMs + " ms");
            System.out.println("Lluvia obtenida: "
                    + resultado.lluvia7dMm() + " mm");
            System.out.println("Estimada: "
                    + resultado.estimada());
            System.out.println("Estado: "
                    + resultado.tendencia());

            assertEquals(1, solicitudes.get());

            assertTrue(
                    duracionMs < 3800,
                    "No se interrumpio la respuesta a tiempo"
            );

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

        } finally {

            servidor.stop(0);
        }
    }

    @Test
    void debeAceptarRespuestaRapida()
            throws Exception {

        HttpServer servidor = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0),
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

            OpenMeteoClientImpl cliente =
                    crearCliente(servidor);

            long inicio = System.nanoTime();

            PronosticoLluviaDto resultado =
                    cliente.consultarPronostico7Dias(1);

            long duracionMs = TimeUnit.NANOSECONDS.toMillis(
                    System.nanoTime() - inicio
            );

            System.out.println(
                    "\n===== CP-TG02: RESPUESTA RAPIDA ====="
            );

            System.out.println("Duracion observada: "
                    + duracionMs + " ms");
            System.out.println("Lluvia obtenida: "
                    + resultado.lluvia7dMm() + " mm");
            System.out.println("Estimada: "
                    + resultado.estimada());
            System.out.println("Estado: "
                    + resultado.tendencia());

            assertEquals(
                    new BigDecimal("70.00"),
                    resultado.lluvia7dMm()
            );

            assertFalse(resultado.estimada());

            assertEquals("EN VIVO", resultado.tendencia());

            verificarGuardado(
                    OrigenClimatico.OPEN_METEO,
                    "70.00",
                    false
            );

            verify(repositorio, never())
                    .findTop5ByEmbalseIdAndOrigenOrderByFechaHoraDescIdDesc(
                            1, OrigenClimatico.OPEN_METEO
                    );

        } finally {

            servidor.stop(0);
        }
    }

    private OpenMeteoClientImpl crearCliente(
            HttpServer servidor) {

        String url = "http://127.0.0.1:"
                + servidor.getAddress().getPort()
                + "/forecast";

        RestClient clienteHttp = new RestClientConfig()
                .openMeteoRestClient(url, 3000);

        return new OpenMeteoClientImpl(
                clienteHttp,
                embalseRepository,
                repositorio
        );
    }

    private LecturaClimatica crearLectura(String lluvia) {

        LecturaClimatica lectura = new LecturaClimatica();

        lectura.setLluvia7dMm(new BigDecimal(lluvia));
        lectura.setOrigen(OrigenClimatico.OPEN_METEO);
        lectura.setEstimada(false);

        return lectura;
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

        System.out.println("Origen: "
                + guardada.getOrigen());
    }
}