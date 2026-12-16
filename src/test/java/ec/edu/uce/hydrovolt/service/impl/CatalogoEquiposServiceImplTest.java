package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.catalogo.GeneradorRequest;
import ec.edu.uce.hydrovolt.dto.catalogo.UpsRequest;
import ec.edu.uce.hydrovolt.exception.BusinessValidationException;
import ec.edu.uce.hydrovolt.exception.ResourceNotFoundException;
import ec.edu.uce.hydrovolt.model.Generador;
import ec.edu.uce.hydrovolt.model.Ups;
import ec.edu.uce.hydrovolt.repository.GeneradorRepository;
import ec.edu.uce.hydrovolt.repository.PlantaRepository;
import ec.edu.uce.hydrovolt.repository.UpsRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CatalogoEquiposServiceImplTest {

    @Mock
    private GeneradorRepository generadorRepository;

    @Mock
    private UpsRepository upsRepository;

    @Mock
    private PlantaRepository plantaRepository;

    @InjectMocks
    private CatalogoEquiposServiceImpl service;

    @Test
    void listarGeneradoresRetornaOrdenadosPorMarcaYModelo() {
        Generador g = crearEntidadGenerador(1, "Caterpillar", "C9");
        when(generadorRepository.findAllByOrderByMarcaAscModeloAsc()).thenReturn(List.of(g));

        List<Generador> resultado = service.listarGeneradores();

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).getMarca()).isEqualTo("Caterpillar");
    }

    @Test
    void crearGeneradorValidoGuardaConLimpiezaDeEspaciosYBordesPermitidos() {
        GeneradorRequest request = new GeneradorRequest(
                "  Volvo Penta ",
                " TAD734GE ",
                new BigDecimal("200.00"),
                new BigDecimal("0.0300"),
                new BigDecimal("0.0900"),
                new BigDecimal("0.1500")
        );
        when(generadorRepository.existsByMarcaIgnoreCaseAndModeloIgnoreCase("Volvo Penta", "TAD734GE"))
                .thenReturn(false);
        when(generadorRepository.save(any(Generador.class))).thenAnswer(inv -> inv.getArgument(0));

        Generador creado = service.crearGenerador(request);

        assertThat(creado.getMarca()).isEqualTo("Volvo Penta");
        assertThat(creado.getModelo()).isEqualTo("TAD734GE");
        assertThat(creado.getConsumoGalKwh50()).isEqualByComparingTo("0.0300");
        assertThat(creado.getConsumoGalKwh100()).isEqualByComparingTo("0.1500");
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.00", "-10.50"})
    void crearGeneradorRechazaPotenciaNoPositiva(String potenciaInvalida) {
        GeneradorRequest request = new GeneradorRequest(
                "Caterpillar", "C15", new BigDecimal(potenciaInvalida),
                new BigDecimal("0.0780"), new BigDecimal("0.0720"), new BigDecimal("0.0700")
        );

        assertThatThrownBy(() -> service.crearGenerador(request))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("potencia");
        verify(generadorRepository, never()).save(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.0299", "0.0000", "0.1501", "0.2500"})
    void crearGeneradorRechazaConsumosFueraDeRango(String consumoInvalido) {
        BigDecimal invalido = new BigDecimal(consumoInvalido);
        GeneradorRequest req50 = new GeneradorRequest(
                "Cummins", "X1", new BigDecimal("100.00"),
                invalido, new BigDecimal("0.0750"), new BigDecimal("0.0700")
        );
        GeneradorRequest req75 = new GeneradorRequest(
                "Cummins", "X2", new BigDecimal("100.00"),
                new BigDecimal("0.0750"), invalido, new BigDecimal("0.0700")
        );
        GeneradorRequest req100 = new GeneradorRequest(
                "Cummins", "X3", new BigDecimal("100.00"),
                new BigDecimal("0.0750"), new BigDecimal("0.0700"), invalido
        );

        assertThatThrownBy(() -> service.crearGenerador(req50))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("0.03 y 0.15");
        assertThatThrownBy(() -> service.crearGenerador(req75))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("0.03 y 0.15");
        assertThatThrownBy(() -> service.crearGenerador(req100))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("0.03 y 0.15");
        verify(generadorRepository, never()).save(any());
    }

    @Test
    void crearGeneradorRechazaMarcaOModeloDuplicado() {
        GeneradorRequest request = new GeneradorRequest(
                "Caterpillar", "C9", new BigDecimal("250.00"),
                new BigDecimal("0.0780"), new BigDecimal("0.0720"), new BigDecimal("0.0700")
        );
        when(generadorRepository.existsByMarcaIgnoreCaseAndModeloIgnoreCase("Caterpillar", "C9"))
                .thenReturn(true);

        assertThatThrownBy(() -> service.crearGenerador(request))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("Ya existe un generador");
        verify(generadorRepository, never()).save(any());
    }

    @Test
    void actualizarGeneradorExitosoYRechazaColisionDeMarcaModeloConOtroRegistro() {
        Generador existente = crearEntidadGenerador(2, "Cummins", "C150D6");
        when(generadorRepository.findById(2)).thenReturn(Optional.of(existente));

        GeneradorRequest colision = new GeneradorRequest(
                "Caterpillar", "C9", new BigDecimal("250.00"),
                new BigDecimal("0.0780"), new BigDecimal("0.0720"), new BigDecimal("0.0700")
        );
        when(generadorRepository.existsByMarcaIgnoreCaseAndModeloIgnoreCaseAndIdNot("Caterpillar", "C9", 2))
                .thenReturn(true);

        assertThatThrownBy(() -> service.actualizarGenerador(2, colision))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("Ya existe otro generador");

        GeneradorRequest actualizacion = new GeneradorRequest(
                "Cummins", "C150D6-Pro", new BigDecimal("160.00"),
                new BigDecimal("0.0800"), new BigDecimal("0.0750"), new BigDecimal("0.0720")
        );
        when(generadorRepository.existsByMarcaIgnoreCaseAndModeloIgnoreCaseAndIdNot("Cummins", "C150D6-Pro", 2))
                .thenReturn(false);
        when(generadorRepository.save(existente)).thenReturn(existente);

        Generador actualizado = service.actualizarGenerador(2, actualizacion);
        assertThat(actualizado.getModelo()).isEqualTo("C150D6-Pro");
        assertThat(actualizado.getPotenciaKw()).isEqualByComparingTo("160.00");
    }

    @Test
    void eliminarGeneradorBloqueaSiEstaAsignadoAUnaPlanta() {
        Generador c9 = crearEntidadGenerador(1, "Caterpillar", "C9");
        when(generadorRepository.findById(1)).thenReturn(Optional.of(c9));
        when(plantaRepository.existsByGeneradorId(1)).thenReturn(true);

        assertThatThrownBy(() -> service.eliminarGenerador(1))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("asignado a una planta");
        verify(generadorRepository, never()).delete(any());
    }

    @Test
    void eliminarGeneradorExitosoCuandoNoEstaEnUso() {
        Generador libre = crearEntidadGenerador(3, "Perkins", "2206C-E13TAG3");
        when(generadorRepository.findById(3)).thenReturn(Optional.of(libre));
        when(plantaRepository.existsByGeneradorId(3)).thenReturn(false);

        service.eliminarGenerador(3);

        verify(generadorRepository).delete(libre);
    }

    @Test
    void crearUpsValidaAceptaLimitesExactosDeEficiencia() {
        UpsRequest requestMin = new UpsRequest("APC", "SRT-5K", new BigDecimal("5000.00"), new BigDecimal("0.50"));
        UpsRequest requestMax = new UpsRequest("Eaton", "9PX-11K", new BigDecimal("11000.00"), new BigDecimal("0.99"));
        when(upsRepository.existsByMarcaIgnoreCaseAndModeloIgnoreCase(any(), any())).thenReturn(false);
        when(upsRepository.save(any(Ups.class))).thenAnswer(inv -> inv.getArgument(0));

        Ups creadaMin = service.crearUps(requestMin);
        Ups creadaMax = service.crearUps(requestMax);

        assertThat(creadaMin.getEficiencia()).isEqualByComparingTo("0.50");
        assertThat(creadaMax.getEficiencia()).isEqualByComparingTo("0.99");
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.49", "0.00", "1.00", "1.20"})
    void crearUpsRechazaEficienciaFueraDeRango(String eficienciaInvalida) {
        UpsRequest request = new UpsRequest(
                "APC", "Test", new BigDecimal("10000.00"), new BigDecimal(eficienciaInvalida)
        );

        assertThatThrownBy(() -> service.crearUps(request))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("0.50 y 0.99");
        verify(upsRepository, never()).save(any());
    }

    @Test
    void crearUpsRechazaCapacidadNoPositivaODuplicada() {
        UpsRequest capCero = new UpsRequest("APC", "Zero", BigDecimal.ZERO, new BigDecimal("0.90"));
        assertThatThrownBy(() -> service.crearUps(capCero))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("capacidad");

        UpsRequest duplicada = new UpsRequest("APC", "Smart-UPS SRT", new BigDecimal("10000.00"), new BigDecimal("0.92"));
        when(upsRepository.existsByMarcaIgnoreCaseAndModeloIgnoreCase("APC", "Smart-UPS SRT")).thenReturn(true);

        assertThatThrownBy(() -> service.crearUps(duplicada))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("Ya existe una UPS");
        verify(upsRepository, never()).save(any());
    }

    @Test
    void actualizarYEliminarUpsVerificaDuplicadosBloqueoEnUsoYNoEncontrado() {
        Ups upsEnUso = crearEntidadUps(1, "APC", "Smart-UPS SRT");
        when(upsRepository.findById(1)).thenReturn(Optional.of(upsEnUso));
        when(plantaRepository.existsByUpsId(1)).thenReturn(true);

        assertThatThrownBy(() -> service.eliminarUps(1))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("asignada a una planta");
        verify(upsRepository, never()).delete(any());

        Ups upsLibre = crearEntidadUps(2, "Eaton", "9PX 6000i");
        when(upsRepository.findById(2)).thenReturn(Optional.of(upsLibre));
        when(upsRepository.existsByMarcaIgnoreCaseAndModeloIgnoreCaseAndIdNot("Eaton", "9PX 8000i", 2))
                .thenReturn(false);
        when(upsRepository.save(upsLibre)).thenReturn(upsLibre);

        Ups actualizada = service.actualizarUps(
                2, new UpsRequest("Eaton", "9PX 8000i", new BigDecimal("8000.00"), new BigDecimal("0.95")));
        assertThat(actualizada.getCapacidadWh()).isEqualByComparingTo("8000.00");

        when(plantaRepository.existsByUpsId(2)).thenReturn(false);
        service.eliminarUps(2);
        verify(upsRepository).delete(upsLibre);

        when(upsRepository.findById(99)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.obtenerUps(99))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void validacionesNulosTextosLargoYListarUpsYColisionActualizarUps() {
        Ups upsSeed = crearEntidadUps(1, "APC", "Smart-UPS SRT");
        when(upsRepository.findAllByOrderByMarcaAscModeloAsc()).thenReturn(List.of(upsSeed));
        assertThat(service.listarUps()).hasSize(1);

        assertThatThrownBy(() -> service.obtenerGenerador(null))
                .isInstanceOf(BusinessValidationException.class);
        assertThatThrownBy(() -> service.obtenerUps(null))
                .isInstanceOf(BusinessValidationException.class);
        assertThatThrownBy(() -> service.crearGenerador(null))
                .isInstanceOf(BusinessValidationException.class);
        assertThatThrownBy(() -> service.crearUps(null))
                .isInstanceOf(BusinessValidationException.class);

        GeneradorRequest marcaVacia = new GeneradorRequest(
                "   ", "M1", new BigDecimal("100.00"),
                new BigDecimal("0.0700"), new BigDecimal("0.0700"), new BigDecimal("0.0700"));
        assertThatThrownBy(() -> service.crearGenerador(marcaVacia))
                .isInstanceOf(BusinessValidationException.class);

        GeneradorRequest marcaLarga = new GeneradorRequest(
                "A".repeat(41), "M1", new BigDecimal("100.00"),
                new BigDecimal("0.0700"), new BigDecimal("0.0700"), new BigDecimal("0.0700"));
        assertThatThrownBy(() -> service.crearGenerador(marcaLarga))
                .isInstanceOf(BusinessValidationException.class);

        when(generadorRepository.findById(999)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.obtenerGenerador(999))
                .isInstanceOf(ResourceNotFoundException.class);

        Ups upsOtra = crearEntidadUps(2, "Eaton", "9PX");
        when(upsRepository.findById(2)).thenReturn(Optional.of(upsOtra));
        when(upsRepository.existsByMarcaIgnoreCaseAndModeloIgnoreCaseAndIdNot("APC", "Smart-UPS SRT", 2))
                .thenReturn(true);
        assertThatThrownBy(() -> service.actualizarUps(
                2, new UpsRequest("APC", "Smart-UPS SRT", new BigDecimal("10000.00"), new BigDecimal("0.92"))))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("Ya existe otra UPS");
    }

    private Generador crearEntidadGenerador(Integer id, String marca, String modelo) {
        Generador g = new Generador();
        g.setId(id);
        g.setMarca(marca);
        g.setModelo(modelo);
        g.setPotenciaKw(new BigDecimal("250.00"));
        g.setConsumoGalKwh50(new BigDecimal("0.0780"));
        g.setConsumoGalKwh75(new BigDecimal("0.0720"));
        g.setConsumoGalKwh100(new BigDecimal("0.0700"));
        return g;
    }

    private Ups crearEntidadUps(Integer id, String marca, String modelo) {
        Ups u = new Ups();
        u.setId(id);
        u.setMarca(marca);
        u.setModelo(modelo);
        u.setCapacidadWh(new BigDecimal("10000.00"));
        u.setEficiencia(new BigDecimal("0.92"));
        return u;
    }
}
