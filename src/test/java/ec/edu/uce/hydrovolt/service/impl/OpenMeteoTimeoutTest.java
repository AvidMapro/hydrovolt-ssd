package ec.edu.uce.hydrovolt.service.impl;

import com.sun.net.httpserver.HttpServer;

import ec.edu.uce.hydrovolt.config.RestClientConfig;
import ec.edu.uce.hydrovolt.dto.embalse.PronosticoLluviaDto;
import ec.edu.uce.hydrovolt.model.Embalse;
import ec.edu.uce.hydrovolt.model.LecturaClimatica;
import ec.edu.uce.hydrovolt.model.enums.OrigenClimatico;
import ec.edu.uce.hydrovolt.repository.EmbalseRepository;
import ec.edu.uce.hydrovolt.repository.LecturaClimaticaRepository;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OpenMeteoTimeoutTest {

    @Test
    void debeActivarRespaldoAnteServidorLento()
            throws Exception {

        AtomicInteger solicitudes = new AtomicInteger();

        HttpServer servidor = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0),
                0
        );

        servidor.createContext("/forecast", intercambio -> {

            solicitudes.incrementAndGet();

            try {

                Thread.sleep(5000);

                intercambio.sendResponseHeaders(503, -1);

            } catch (InterruptedException ex) {

                Thread.currentThread().interrupt();

            } finally {

                intercambio.close();
            }
        });

        servidor.start();

        try {

            String url = "http://127.0.0.1:"
                    + servidor.getAddress().getPort()
                    + "/forecast";

            RestClient clienteHttp = new RestClientConfig()
                    .openMeteoRestClient(url, 3000);

            EmbalseRepository embalseRepository =
                    mock(EmbalseRepository.class);

            LecturaClimaticaRepository repositorio =
                    mock(LecturaClimaticaRepository.class);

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

            OpenMeteoClientImpl cliente =
                    new OpenMeteoClientImpl(
                            clienteHttp,
                            embalseRepository,
                            repositorio
                    );

            long inicio = System.nanoTime();

            PronosticoLluviaDto resultado =
                    cliente.consultarPronostico7Dias(1);

            long duracionMs = TimeUnit.NANOSECONDS.toMillis(
                    System.nanoTime() - inicio
            );

            System.out.println(
                    "\n===== RESULTADO PRUEBA TIMEOUT ====="
            );

            System.out.println("Retraso del servidor: 5000 ms");
            System.out.println("Timeout configurado: 3000 ms");
            System.out.println("Duracion observada: "
                    + duracionMs + " ms");
            System.out.println("Promedio esperado: 62.30 mm");
            System.out.println("Promedio obtenido: "
                    + resultado.lluvia7dMm() + " mm");
            System.out.println("Estimada: "
                    + resultado.estimada());
            System.out.println("Estado: "
                    + resultado.tendencia());

            assertEquals(1, solicitudes.get());

            assertEquals(
                    new BigDecimal("62.30"),
                    resultado.lluvia7dMm()
            );

            assertTrue(resultado.estimada());

            assertEquals("ESTIMADO", resultado.tendencia());

            assertTrue(
                    duracionMs < 4500,
                    "El cliente no interrumpio la espera a tiempo"
            );

            ArgumentCaptor<LecturaClimatica> captor =
                    ArgumentCaptor.forClass(
                            LecturaClimatica.class
                    );

            verify(repositorio).save(captor.capture());

            LecturaClimatica guardada = captor.getValue();

            assertEquals(
                    OrigenClimatico.RESPALDO_HISTORICO,
                    guardada.getOrigen()
            );

            assertTrue(guardada.isEstimada());

            assertEquals(
                    new BigDecimal("62.30"),
                    guardada.getLluvia7dMm()
            );

            System.out.println("Origen: "
                    + guardada.getOrigen());

            System.out.println(
                    "===================================="
            );

        } finally {

            servidor.stop(0);
        }
    }

    private LecturaClimatica crearLectura(String lluvia) {

        LecturaClimatica lectura = new LecturaClimatica();

        lectura.setLluvia7dMm(new BigDecimal(lluvia));
        lectura.setOrigen(OrigenClimatico.OPEN_METEO);
        lectura.setEstimada(false);

        return lectura;
    }
}