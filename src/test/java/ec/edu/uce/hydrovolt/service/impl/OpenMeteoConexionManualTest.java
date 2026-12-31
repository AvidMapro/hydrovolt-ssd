
package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.config.RestClientConfig;
import ec.edu.uce.hydrovolt.dto.embalse.PronosticoLluviaDto;
import ec.edu.uce.hydrovolt.model.Embalse;
import ec.edu.uce.hydrovolt.repository.EmbalseRepository;
import ec.edu.uce.hydrovolt.repository.LecturaClimaticaRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@EnabledIfSystemProperty(
        named = "hydrovolt.prueba.openmeteo",
        matches = "true"
)
class OpenMeteoConexionManualTest {

    @Test
    void debeConsultarPronosticoReal() {

        EmbalseRepository repositorio =
                mock(EmbalseRepository.class);

        Embalse mazar = crearEmbalse(
                1, "Mazar",
                "-2.59640", "-78.62470"
        );

        Embalse amaluza = crearEmbalse(
                2, "Amaluza",
                "-2.57360", "-78.59190"
        );

        when(repositorio.findById(1))
                .thenReturn(Optional.of(mazar));

        when(repositorio.findById(2))
                .thenReturn(Optional.of(amaluza));

        RestClientConfig configuracion =
                new RestClientConfig();

        RestClient restClient =
                configuracion.openMeteoRestClient(
                        "https://api.open-meteo.com/v1/forecast",
                        3000
                );

        OpenMeteoClientImpl cliente =
                new OpenMeteoClientImpl(
                        restClient,
                        repositorio,
                        mock(LecturaClimaticaRepository.class)
                );

        comprobarPronostico(cliente, mazar);
        comprobarPronostico(cliente, amaluza);
    }

    private Embalse crearEmbalse(
            Integer id,
            String nombre,
            String latitud,
            String longitud) {

        Embalse embalse = new Embalse();

        embalse.setId(id);
        embalse.setNombre(nombre);
        embalse.setLatitud(new BigDecimal(latitud));
        embalse.setLongitud(new BigDecimal(longitud));

        return embalse;
    }

    private void comprobarPronostico(
            OpenMeteoClientImpl cliente,
            Embalse embalse) {

        long inicio = System.nanoTime();

        PronosticoLluviaDto resultado =
                cliente.consultarPronostico7Dias(
                        embalse.getId()
                );

        long duracionMs =
                (System.nanoTime() - inicio) / 1_000_000;

        assertNotNull(resultado);
        assertNotNull(resultado.lluvia7dMm());
        assertTrue(resultado.lluvia7dMm().signum() >= 0);
        assertFalse(resultado.estimada());
        assertEquals("EN VIVO", resultado.tendencia());

        System.out.println(
                "\n===== PRONOSTICO OPEN-METEO ====="
        );

        System.out.println(
                "Embalse: " + embalse.getNombre()
        );

        System.out.println(
                "Latitud: " + embalse.getLatitud()
        );

        System.out.println(
                "Longitud: " + embalse.getLongitud()
        );

        System.out.println(
                "Lluvia acumulada 7 dias: "
                        + resultado.lluvia7dMm() + " mm"
        );

        System.out.println(
                "Estimada: " + resultado.estimada()
        );

        System.out.println(
                "Estado: " + resultado.tendencia()
        );

        System.out.println(
                "Tiempo de respuesta: "
                        + duracionMs + " ms"
        );

        System.out.println(
                "================================"
        );
    }
}
