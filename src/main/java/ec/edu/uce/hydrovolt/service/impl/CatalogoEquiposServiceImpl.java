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
import ec.edu.uce.hydrovolt.service.CatalogoEquiposService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class CatalogoEquiposServiceImpl implements CatalogoEquiposService {

    private static final BigDecimal MIN_CONSUMO_GAL_KWH = new BigDecimal("0.0300");
    private static final BigDecimal MAX_CONSUMO_GAL_KWH = new BigDecimal("0.1500");
    private static final BigDecimal MIN_EFICIENCIA_UPS = new BigDecimal("0.50");
    private static final BigDecimal MAX_EFICIENCIA_UPS = new BigDecimal("0.99");
    private static final int MAX_LONGITUD_MARCA = 40;
    private static final int MAX_LONGITUD_MODELO = 60;

    private final GeneradorRepository generadorRepository;
    private final UpsRepository upsRepository;
    private final PlantaRepository plantaRepository;

    public CatalogoEquiposServiceImpl(
            GeneradorRepository generadorRepository,
            UpsRepository upsRepository,
            PlantaRepository plantaRepository) {
        this.generadorRepository = generadorRepository;
        this.upsRepository = upsRepository;
        this.plantaRepository = plantaRepository;
    }

    @Override
    public List<Generador> listarGeneradores() {
        return generadorRepository.findAllByOrderByMarcaAscModeloAsc();
    }

    @Override
    public Generador obtenerGenerador(Integer generadorId) {
        if (generadorId == null) {
            throw new BusinessValidationException("El identificador del generador es obligatorio.");
        }
        return generadorRepository.findById(generadorId)
                .orElseThrow(() -> new ResourceNotFoundException("Generador no encontrado con ID: " + generadorId));
    }

    @Override
    @Transactional
    public Generador crearGenerador(GeneradorRequest request) {
        validarDatosGenerador(request);
        String marca = request.marca().trim();
        String modelo = request.modelo().trim();
        if (generadorRepository.existsByMarcaIgnoreCaseAndModeloIgnoreCase(marca, modelo)) {
            throw new BusinessValidationException(
                    "Ya existe un generador registrado con la marca '" + marca + "' y modelo '" + modelo + "'.");
        }
        Generador generador = new Generador();
        aplicarDatosGenerador(generador, marca, modelo, request);
        return generadorRepository.save(generador);
    }

    @Override
    @Transactional
    public Generador actualizarGenerador(Integer generadorId, GeneradorRequest request) {
        validarDatosGenerador(request);
        Generador existente = obtenerGenerador(generadorId);
        String marca = request.marca().trim();
        String modelo = request.modelo().trim();
        if (generadorRepository.existsByMarcaIgnoreCaseAndModeloIgnoreCaseAndIdNot(marca, modelo, generadorId)) {
            throw new BusinessValidationException(
                    "Ya existe otro generador registrado con la marca '" + marca + "' y modelo '" + modelo + "'.");
        }
        aplicarDatosGenerador(existente, marca, modelo, request);
        return generadorRepository.save(existente);
    }

    @Override
    @Transactional
    public void eliminarGenerador(Integer generadorId) {
        Generador existente = obtenerGenerador(generadorId);
        if (plantaRepository.existsByGeneradorId(generadorId)) {
            throw new BusinessValidationException(
                    "No se puede eliminar el generador porque está asignado a una planta.");
        }
        generadorRepository.delete(existente);
    }

    @Override
    public List<Ups> listarUps() {
        return upsRepository.findAllByOrderByMarcaAscModeloAsc();
    }

    @Override
    public Ups obtenerUps(Integer upsId) {
        if (upsId == null) {
            throw new BusinessValidationException("El identificador de la UPS es obligatorio.");
        }
        return upsRepository.findById(upsId)
                .orElseThrow(() -> new ResourceNotFoundException("UPS no encontrada con ID: " + upsId));
    }

    @Override
    @Transactional
    public Ups crearUps(UpsRequest request) {
        validarDatosUps(request);
        String marca = request.marca().trim();
        String modelo = request.modelo().trim();
        if (upsRepository.existsByMarcaIgnoreCaseAndModeloIgnoreCase(marca, modelo)) {
            throw new BusinessValidationException(
                    "Ya existe una UPS registrada con la marca '" + marca + "' y modelo '" + modelo + "'.");
        }
        Ups ups = new Ups();
        aplicarDatosUps(ups, marca, modelo, request);
        return upsRepository.save(ups);
    }

    @Override
    @Transactional
    public Ups actualizarUps(Integer upsId, UpsRequest request) {
        validarDatosUps(request);
        Ups existente = obtenerUps(upsId);
        String marca = request.marca().trim();
        String modelo = request.modelo().trim();
        if (upsRepository.existsByMarcaIgnoreCaseAndModeloIgnoreCaseAndIdNot(marca, modelo, upsId)) {
            throw new BusinessValidationException(
                    "Ya existe otra UPS registrada con la marca '" + marca + "' y modelo '" + modelo + "'.");
        }
        aplicarDatosUps(existente, marca, modelo, request);
        return upsRepository.save(existente);
    }

    @Override
    @Transactional
    public void eliminarUps(Integer upsId) {
        Ups existente = obtenerUps(upsId);
        if (plantaRepository.existsByUpsId(upsId)) {
            throw new BusinessValidationException(
                    "No se puede eliminar la UPS porque está asignada a una planta.");
        }
        upsRepository.delete(existente);
    }

    private void validarDatosGenerador(GeneradorRequest request) {
        if (request == null) {
            throw new BusinessValidationException("Los datos del generador son obligatorios.");
        }
        validarMarcaModelo(request.marca(), request.modelo());
        if (request.potenciaKw() == null || request.potenciaKw().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessValidationException("La potencia nominal del generador debe ser mayor que 0 kW.");
        }
        validarConsumoEspecifico(request.consumoGalKwh50(), "50 %");
        validarConsumoEspecifico(request.consumoGalKwh75(), "75 %");
        validarConsumoEspecifico(request.consumoGalKwh100(), "100 %");
    }

    private void validarConsumoEspecifico(BigDecimal consumo, String etiquetaCarga) {
        if (consumo == null
                || consumo.compareTo(MIN_CONSUMO_GAL_KWH) < 0
                || consumo.compareTo(MAX_CONSUMO_GAL_KWH) > 0) {
            throw new BusinessValidationException(
                    "El consumo de diésel al " + etiquetaCarga + " debe estar entre 0.03 y 0.15 gal/kWh.");
        }
    }

    private void validarDatosUps(UpsRequest request) {
        if (request == null) {
            throw new BusinessValidationException("Los datos de la UPS son obligatorios.");
        }
        validarMarcaModelo(request.marca(), request.modelo());
        if (request.capacidadWh() == null || request.capacidadWh().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessValidationException("La capacidad de la UPS debe ser mayor que 0 Wh.");
        }
        if (request.eficiencia() == null
                || request.eficiencia().compareTo(MIN_EFICIENCIA_UPS) < 0
                || request.eficiencia().compareTo(MAX_EFICIENCIA_UPS) > 0) {
            throw new BusinessValidationException("La eficiencia de la UPS debe estar entre 0.50 y 0.99.");
        }
    }

    private void validarMarcaModelo(String marca, String modelo) {
        validarTextoRequerido(marca, MAX_LONGITUD_MARCA, "marca");
        validarTextoRequerido(modelo, MAX_LONGITUD_MODELO, "modelo");
    }

    private void validarTextoRequerido(String valor, int maxLongitud, String nombreCampo) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new BusinessValidationException("El campo " + nombreCampo + " es obligatorio.");
        }
        if (valor.trim().length() > maxLongitud) {
            throw new BusinessValidationException(
                    "El campo " + nombreCampo + " no puede exceder " + maxLongitud + " caracteres.");
        }
    }

    private void aplicarDatosGenerador(
            Generador generador, String marca, String modelo, GeneradorRequest request) {
        generador.setMarca(marca);
        generador.setModelo(modelo);
        generador.setPotenciaKw(request.potenciaKw());
        generador.setConsumoGalKwh50(request.consumoGalKwh50());
        generador.setConsumoGalKwh75(request.consumoGalKwh75());
        generador.setConsumoGalKwh100(request.consumoGalKwh100());
    }

    private void aplicarDatosUps(Ups ups, String marca, String modelo, UpsRequest request) {
        ups.setMarca(marca);
        ups.setModelo(modelo);
        ups.setCapacidadWh(request.capacidadWh());
        ups.setEficiencia(request.eficiencia());
    }
}
