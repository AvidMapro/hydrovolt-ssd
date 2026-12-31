package ec.edu.uce.hydrovolt.service.impl;

import com.sun.net.httpserver.HttpServer;

import ec.edu.uce.hydrovolt.config.RestClientConfig;
import ec.edu.uce.hydrovolt.dto.embalse.PronosticoLluviaDto;
import ec.edu.uce.hydrovolt.model.LecturaClimatica;
import ec.edu.uce.hydrovolt.model.enums.OrigenClimatico;
import ec.edu.uce.hydrovolt.repository.EmbalseRepository;
import ec.edu.uce.hydrovolt.repository.LecturaClimaticaRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
    "spring.datasource.driver-class-name=org.postgresql.Driver",
    "spring.datasource.url=${HYDROVOLT_MANUAL_DB_URL}",
    "spring.datasource.username=${HYDROVOLT_MANUAL_DB_USER}",
    "spring.datasource.password=${HYDROVOLT_MANUAL_DB_PASSWORD}",
    "spring.jpa.hibernate.ddl-auto=validate",
    "spring.flyway.enabled=true"
})
@EnabledIfSystemProperty(
        named = "hydrovolt.prueba.respaldo",
        matches = "true"
)
class OpenMeteoRespaldoManualTest {

    @Autowired
    private EmbalseRepository embalseRepository;

    @Autowired
    private LecturaClimaticaRepository repositorio;

    @Test
    void debeActivarRespaldoConPostgreSQLReal()
            throws Exception {

        AtomicInteger solicitudes = new AtomicInteger();

        HttpServer servidor = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0),
                0
        );

        servidor.createContext("/forecast", intercambio -> {
            solicitudes.incrementAndGet();

            try {
                intercambio.sendResponseHeaders(503, -1);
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

            OpenMeteoClientImpl cliente =
                    new OpenMeteoClientImpl(
                            clienteHttp,
                            embalseRepository,
                            repositorio
                    );

            comprobarRespaldo(cliente, 1, "Mazar");
            comprobarRespaldo(cliente, 2, "Amaluza");

            assertEquals(2, solicitudes.get());

            System.out.println(
                    "Solicitudes HTTP 503: " + solicitudes.get()
            );

        } finally {
            servidor.stop(0);
        }
    }

    private void comprobarRespaldo(
            OpenMeteoClientImpl cliente,
            Integer embalseId,
            String nombre) {

        List<LecturaClimatica> historial = repositorio
                .findTop5ByEmbalseIdAndOrigenOrderByFechaHoraDescIdDesc(
                        embalseId,
                        OrigenClimatico.OPEN_METEO
                );

        assertFalse(
                historial.isEmpty(),
                "No existe historial para " + nombre
        );

        BigDecimal esperado = historial.stream()
                .map(LecturaClimatica::getLluvia7dMm)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(
                        BigDecimal.valueOf(historial.size()),
                        2,
                        RoundingMode.HALF_UP
                );

        Long idAnterior = repositorio
                .findTopByEmbalseIdOrderByFechaHoraDescIdDesc(
                        embalseId)
                .map(LecturaClimatica::getId)
                .orElse(0L);

        PronosticoLluviaDto resultado =
                cliente.consultarPronostico7Dias(embalseId);

        LecturaClimatica guardada = repositorio
                .findTopByEmbalseIdOrderByFechaHoraDescIdDesc(
                        embalseId)
                .orElseThrow();

        assertTrue(guardada.getId() > idAnterior);

        assertEquals(esperado, resultado.lluvia7dMm());
        assertEquals(esperado, guardada.getLluvia7dMm());

        assertTrue(resultado.estimada());
        assertTrue(guardada.isEstimada());

        assertEquals("ESTIMADO", resultado.tendencia());

        assertEquals(
                OrigenClimatico.RESPALDO_HISTORICO,
                guardada.getOrigen()
        );

        assertNotNull(guardada.getFechaHora());

        System.out.println(
                "\n===== RESPALDO HISTORICO VALIDADO ====="
        );

        System.out.println("Embalse: " + nombre);
        System.out.println("Respuesta HTTP: 503");
        System.out.println("Registros utilizados: "
                + historial.size());
        System.out.println("Promedio esperado: "
                + esperado + " mm");
        System.out.println("Promedio obtenido: "
                + resultado.lluvia7dMm() + " mm");
        System.out.println("ID almacenado: "
                + guardada.getId());
        System.out.println("Estimada: "
                + guardada.isEstimada());
        System.out.println("Origen: "
                + guardada.getOrigen());
        System.out.println("Estado: "
                + resultado.tendencia());

        System.out.println(
                "======================================="
        );
    }
}