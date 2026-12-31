
package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.embalse.PronosticoLluviaDto;
import ec.edu.uce.hydrovolt.model.Embalse;
import ec.edu.uce.hydrovolt.model.LecturaClimatica;
import ec.edu.uce.hydrovolt.model.enums.OrigenClimatico;
import ec.edu.uce.hydrovolt.repository.LecturaClimaticaRepository;
import org.mockito.ArgumentCaptor;
import ec.edu.uce.hydrovolt.repository.EmbalseRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.List;
import java.net.SocketTimeoutException;
import org.springframework.dao.DataAccessResourceFailureException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class OpenMeteoClientImplTest {

    private EmbalseRepository embalseRepository;
    private LecturaClimaticaRepository lecturaClimaticaRepository;
    private MockRestServiceServer servidor;
    private OpenMeteoClientImpl cliente;

    @BeforeEach
    void configurar() {

        embalseRepository = mock(EmbalseRepository.class);

        lecturaClimaticaRepository =
                mock(LecturaClimaticaRepository.class);

        RestClient.Builder builder = RestClient.builder()
                .baseUrl("https://api.open-meteo.com/v1/forecast");

        servidor = MockRestServiceServer.bindTo(builder).build();

        cliente = new OpenMeteoClientImpl(
                builder.build(),
                embalseRepository,
                lecturaClimaticaRepository
        );

        Embalse embalse = new Embalse();
        embalse.setId(1);
        embalse.setNombre("Mazar");
        embalse.setLatitud(new BigDecimal("-2.59640"));
        embalse.setLongitud(new BigDecimal("-78.62470"));

        when(embalseRepository.findById(1))
                .thenReturn(Optional.of(embalse));
    }

    // CP-01: Pronostico valido de siete dias.
    @Test
    void debeCalcularPrecipitacionAcumulada() {

        prepararRespuesta("""
                {
                    "daily": {
                        "time": [
                            "2026-12-29",
                            "2026-12-30",
                            "2026-12-31",
                            "2027-01-01",
                            "2027-01-02",
                            "2027-01-03",
                            "2027-01-04"
                        ],
                        "precipitation_sum": [
                            13.60, 11.20, 21.20,
                            1.80, 7.20, 10.80, 11.70
                        ]
                    }
                }
                """);

        PronosticoLluviaDto resultado =
                cliente.consultarPronostico7Dias(1);

        assertEquals(
                new BigDecimal("77.50"),
                resultado.lluvia7dMm()
        );

        assertFalse(resultado.estimada());
        assertEquals("EN VIVO", resultado.tendencia());

        ArgumentCaptor<LecturaClimatica> captor =
                ArgumentCaptor.forClass(LecturaClimatica.class);

        verify(lecturaClimaticaRepository).save(captor.capture());

        LecturaClimatica guardada = captor.getValue();

        assertEquals(1, guardada.getEmbalse().getId());

        assertEquals(
                new BigDecimal("77.50"),
                guardada.getLluvia7dMm()
        );

        assertNotNull(guardada.getFechaHora());
        assertFalse(guardada.isEstimada());

        assertEquals(
                OrigenClimatico.OPEN_METEO,
                guardada.getOrigen()
        );

        servidor.verify();
    }

    // CP-02: Embalse inexistente.
    @Test
    void debeRechazarEmbalseInexistente() {

        when(embalseRepository.findById(99))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> cliente.consultarPronostico7Dias(99)
        );

        servidor.verify();
    }

    // CP-03: Respuesta sin informacion climatica.
    @Test
    void debeUsarRespaldoAnteRespuestaVacia() {

        prepararRespuesta("{}");

        comprobarSinHistorial();

        servidor.verify();
    }

    // CP-04: Pronostico incompleto.
    @Test
    void debeUsarRespaldoAntePronosticoIncompleto() {

        prepararRespuesta("""
                {
                    "daily": {
                        "time": ["2026-12-29"],
                        "precipitation_sum": [13.60]
                    }
                }
                """);

        comprobarSinHistorial();

        servidor.verify();
    }

    // CP-05: Precipitacion negativa.
    @Test
    void debeUsarRespaldoAntePrecipitacionNegativa() {

        prepararRespuesta(
                generarRespuesta("1, 2, 3, -4, 5, 6, 7")
        );

        comprobarSinHistorial();

        servidor.verify();
    }

    // CP-06: Precipitacion nula.
    @Test
    void debeUsarRespaldoAntePrecipitacionNula() {

        prepararRespuesta(
                generarRespuesta("1, 2, null, 4, 5, 6, 7")
        );

        comprobarSinHistorial();

        servidor.verify();
    }

    // CP-07: Ausencia real de precipitaciones.
    @Test
    void debeAceptarPrecipitacionCero() {

        prepararRespuesta(
                generarRespuesta("0, 0, 0, 0, 0, 0, 0")
        );

        PronosticoLluviaDto resultado =
                cliente.consultarPronostico7Dias(1);

        assertEquals(
                new BigDecimal("0.00"),
                resultado.lluvia7dMm()
        );

        assertFalse(resultado.estimada());

        servidor.verify();
    }

    // CP-08: Una respuesta invalida no se guarda como OPEN_METEO.
    @Test
    void debeIdentificarPronosticoInvalidoComoNoDisponible() {

        prepararRespuesta("{}");

        comprobarSinHistorial();

        servidor.verify();
    }

    // CP-09: Un embalse inexistente no genera registros.
    @Test
    void noDebeGuardarEmbalseInexistente() {

        when(embalseRepository.findById(99))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> cliente.consultarPronostico7Dias(99)
        );

        verifyNoInteractions(lecturaClimaticaRepository);

        servidor.verify();
    }

    // CP-10: Error HTTP con cinco pronosticos disponibles.
    @Test
    void debeCalcularPromedioHistorico() {

        when(lecturaClimaticaRepository
                .findTop5ByEmbalseIdAndOrigenOrderByFechaHoraDescIdDesc(
                        1, OrigenClimatico.OPEN_METEO))
                .thenReturn(List.of(
                        crearLectura("80.00"),
                        crearLectura("70.00"),
                        crearLectura("60.00"),
                        crearLectura("50.00"),
                        crearLectura("40.00")
                ));

        servidor.expect(method(HttpMethod.GET))
                .andRespond(withServiceUnavailable());

        PronosticoLluviaDto resultado =
                cliente.consultarPronostico7Dias(1);

        assertEquals(
                new BigDecimal("60.00"),
                resultado.lluvia7dMm()
        );

        assertTrue(resultado.estimada());
        assertEquals("ESTIMADO", resultado.tendencia());

        comprobarRegistro(
                "60.00",
                OrigenClimatico.RESPALDO_HISTORICO
        );

        servidor.verify();
    }

    // CP-11: Tiempo de espera agotado con un registro disponible.
    @Test
    void debeUsarHistorialAnteTimeout() {

        when(lecturaClimaticaRepository
                .findTop5ByEmbalseIdAndOrigenOrderByFechaHoraDescIdDesc(
                        1, OrigenClimatico.OPEN_METEO))
                .thenReturn(List.of(crearLectura("77.50")));

        servidor.expect(method(HttpMethod.GET))
                .andRespond(withException(
                        new SocketTimeoutException("Timeout simulado")
                ));

        PronosticoLluviaDto resultado =
                cliente.consultarPronostico7Dias(1);

        assertEquals(
                new BigDecimal("77.50"),
                resultado.lluvia7dMm()
        );

        assertTrue(resultado.estimada());

        comprobarRegistro(
                "77.50",
                OrigenClimatico.RESPALDO_HISTORICO
        );

        servidor.verify();
    }

    // CP-12: API no disponible y ausencia de historial.
    @Test
    void debeIdentificarAusenciaDeHistorial() {

        servidor.expect(method(HttpMethod.GET))
                .andRespond(withServiceUnavailable());

        comprobarSinHistorial();

        servidor.verify();
    }

    // CP-13: Promedio historico con redondeo.
    @Test
    void debeRedondearPromedioHistorico() {

        when(lecturaClimaticaRepository
                .findTop5ByEmbalseIdAndOrigenOrderByFechaHoraDescIdDesc(
                        1, OrigenClimatico.OPEN_METEO))
                .thenReturn(List.of(
                        crearLectura("10.00"),
                        crearLectura("20.00"),
                        crearLectura("20.00")
                ));

        servidor.expect(method(HttpMethod.GET))
                .andRespond(withServiceUnavailable());

        PronosticoLluviaDto resultado =
                cliente.consultarPronostico7Dias(1);

        assertEquals(
                new BigDecimal("16.67"),
                resultado.lluvia7dMm()
        );

        assertTrue(resultado.estimada());

        comprobarRegistro(
                "16.67",
                OrigenClimatico.RESPALDO_HISTORICO
        );

        servidor.verify();
    }

    // CP-14: Un fallo de persistencia no es un fallo de Open-Meteo.
    @Test
    void noDebeConfundirErrorDeBaseDeDatosConErrorDeApi() {

        prepararRespuesta(
                generarRespuesta("1, 2, 3, 4, 5, 6, 7")
        );

        when(lecturaClimaticaRepository.save(
                any(LecturaClimatica.class)))
                .thenThrow(new DataAccessResourceFailureException(
                        "PostgreSQL no disponible"
                ));

        assertThrows(
                DataAccessResourceFailureException.class,
                () -> cliente.consultarPronostico7Dias(1)
        );

        verify(lecturaClimaticaRepository, never())
                .findTop5ByEmbalseIdAndOrigenOrderByFechaHoraDescIdDesc(
                        anyInt(), any(OrigenClimatico.class)
                );

        servidor.verify();
    }

    private LecturaClimatica crearLectura(String lluvia) {

        LecturaClimatica lectura = new LecturaClimatica();

        lectura.setLluvia7dMm(new BigDecimal(lluvia));
        lectura.setOrigen(OrigenClimatico.OPEN_METEO);
        lectura.setEstimada(false);

        return lectura;
    }

    private void comprobarSinHistorial() {

        when(lecturaClimaticaRepository
                .findTop5ByEmbalseIdAndOrigenOrderByFechaHoraDescIdDesc(
                        1, OrigenClimatico.OPEN_METEO))
                .thenReturn(List.of());

        PronosticoLluviaDto resultado =
                cliente.consultarPronostico7Dias(1);

        assertEquals(
                new BigDecimal("0.00"),
                resultado.lluvia7dMm()
        );

        assertTrue(resultado.estimada());

        assertEquals(
                "NO DISPONIBLE",
                resultado.tendencia()
        );

        comprobarRegistro(
                "0.00",
                OrigenClimatico.SIN_HISTORIAL
        );
    }

    private void comprobarRegistro(
            String lluvia,
            OrigenClimatico origen) {

        ArgumentCaptor<LecturaClimatica> captor =
                ArgumentCaptor.forClass(LecturaClimatica.class);

        verify(lecturaClimaticaRepository)
                .findTop5ByEmbalseIdAndOrigenOrderByFechaHoraDescIdDesc(
                        1, OrigenClimatico.OPEN_METEO
                );

        verify(lecturaClimaticaRepository).save(captor.capture());

        LecturaClimatica guardada = captor.getValue();

        assertEquals(1, guardada.getEmbalse().getId());
        assertEquals(new BigDecimal(lluvia), guardada.getLluvia7dMm());
        assertEquals(origen, guardada.getOrigen());
        assertTrue(guardada.isEstimada());
        assertNotNull(guardada.getFechaHora());
    }

    // Configura una respuesta HTTP simulada.
    private void prepararRespuesta(String json) {

        servidor.expect(method(HttpMethod.GET))
                .andExpect(queryParam("latitude", "-2.59640"))
                .andExpect(queryParam("longitude", "-78.62470"))
                .andExpect(queryParam("daily", "precipitation_sum"))
                .andExpect(queryParam("forecast_days", "7"))
                .andExpect(queryParam("timezone", "America/Guayaquil"))
                .andRespond(
                        withSuccess(json, MediaType.APPLICATION_JSON)
                );
    }

    // Genera respuestas para los casos de prueba.
    private String generarRespuesta(String precipitaciones) {

        return """
                {
                    "daily": {
                        "time": [
                            "2026-12-29",
                            "2026-12-30",
                            "2026-12-31",
                            "2027-01-01",
                            "2027-01-02",
                            "2027-01-03",
                            "2027-01-04"
                        ],
                        "precipitation_sum": [%s]
                    }
                }
                """.formatted(precipitaciones);
    }
}
