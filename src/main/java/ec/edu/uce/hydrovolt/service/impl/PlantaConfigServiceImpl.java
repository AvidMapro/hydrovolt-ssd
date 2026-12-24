package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.planta.AreaRequest;
import ec.edu.uce.hydrovolt.dto.planta.PlantaConfigRequest;
import ec.edu.uce.hydrovolt.dto.planta.PlantaResumenDto;
import ec.edu.uce.hydrovolt.exception.BusinessValidationException;
import ec.edu.uce.hydrovolt.exception.ResourceNotFoundException;
import ec.edu.uce.hydrovolt.model.Area;
import ec.edu.uce.hydrovolt.model.Generador;
import ec.edu.uce.hydrovolt.model.Planta;
import ec.edu.uce.hydrovolt.model.Ups;
import ec.edu.uce.hydrovolt.model.enums.PrioridadArea;
import ec.edu.uce.hydrovolt.repository.AreaRepository;
import ec.edu.uce.hydrovolt.repository.GeneradorRepository;
import ec.edu.uce.hydrovolt.repository.PlantaRepository;
import ec.edu.uce.hydrovolt.repository.UpsRepository;
import ec.edu.uce.hydrovolt.service.PlantaConfigService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.regex.Pattern;

@Service
@Transactional(readOnly = true)
public class PlantaConfigServiceImpl implements PlantaConfigService {

    private static final Logger LOGGER = LoggerFactory.getLogger(PlantaConfigServiceImpl.class);
    private static final int MAX_LONGITUD_NOMBRE = 100;
    private static final Pattern PATRON_RUC = Pattern.compile("^\\d{13}$");
    private static final BigDecimal CIEN = new BigDecimal("100");
    private static final BigDecimal UMBRAL_DIESEL_BAJO = new BigDecimal("20.00");
    private static final String MSG_PLANTA_ID_OBLIGATORIO = "El identificador de la planta es obligatorio.";
    private static final String MSG_AREA_ID_OBLIGATORIO = "El identificador del área es obligatorio.";

    private final PlantaRepository plantaRepository;
    private final AreaRepository areaRepository;
    private final GeneradorRepository generadorRepository;
    private final UpsRepository upsRepository;

    public PlantaConfigServiceImpl(
            PlantaRepository plantaRepository,
            AreaRepository areaRepository,
            GeneradorRepository generadorRepository,
            UpsRepository upsRepository) {
        this.plantaRepository = plantaRepository;
        this.areaRepository = areaRepository;
        this.generadorRepository = generadorRepository;
        this.upsRepository = upsRepository;
    }

    @Override
    public Planta obtenerPlantaPrincipal() {
        return buscarPlantaPrincipal();
    }

    @Override
    public PlantaResumenDto obtenerResumenPlanta() {
        Planta planta = buscarPlantaPrincipal();
        List<Area> areas = areaRepository.findByPlantaIdOrderByPrioridadAscNombreAsc(planta.getId());

        BigDecimal totalP1 = sumarConsumoActivoPorPrioridad(areas, PrioridadArea.P1);
        BigDecimal totalP2 = sumarConsumoActivoPorPrioridad(areas, PrioridadArea.P2);
        BigDecimal totalP3 = sumarConsumoActivoPorPrioridad(areas, PrioridadArea.P3);
        BigDecimal totalP4 = sumarConsumoActivoPorPrioridad(areas, PrioridadArea.P4);
        BigDecimal consumoTotal = normalizarEscala(totalP1.add(totalP2).add(totalP3).add(totalP4));

        Generador generador = planta.getGenerador();
        BigDecimal capacidadGenerador = normalizarEscala(generador.getPotenciaKw());
        BigDecimal porcentajeCarga = calcularPorcentaje(consumoTotal, capacidadGenerador);
        BigDecimal porcentajeTanque = calcularPorcentaje(
                planta.getDieselActualGal(), planta.getCapacidadTanqueGal());

        boolean dieselBajo = porcentajeTanque.compareTo(UMBRAL_DIESEL_BAJO) < 0;
        boolean sobrecargaTotal = consumoTotal.compareTo(capacidadGenerador) > 0;
        boolean alertaSobrecargaP1 = totalP1.compareTo(capacidadGenerador) > 0;
        String mensajeAlertaP1 = alertaSobrecargaP1
                ? construirMensajeSobrecargaP1(totalP1, generador)
                : null;

        return new PlantaResumenDto(
                planta,
                totalP1,
                totalP2,
                totalP3,
                totalP4,
                consumoTotal,
                capacidadGenerador,
                porcentajeCarga,
                porcentajeTanque,
                dieselBajo,
                sobrecargaTotal,
                alertaSobrecargaP1,
                mensajeAlertaP1);
    }

    @Override
    @Transactional
    public Planta actualizarPlanta(Integer plantaId, PlantaConfigRequest request) {
        validarDatosPlanta(plantaId, request);

        Planta planta = buscarPlantaConEquipos(plantaId);
        String nombre = request.nombre().trim();
        String ruc = request.ruc().trim();

        validarUnicidadPlanta(plantaId, nombre, ruc);

        Generador generador = buscarGenerador(request.generadorId());
        Ups ups = request.upsId() != null ? buscarUps(request.upsId()) : null;

        BigDecimal sumaP1 = sumarConsumoP1Activo(plantaId, null);
        validarCapacidadGeneradorParaP1(sumaP1, generador);

        planta.setNombre(nombre);
        planta.setRuc(ruc);
        planta.setCapacidadTanqueGal(normalizarEscala(request.capacidadTanqueGal()));
        planta.setDieselActualGal(normalizarEscala(request.dieselActualGal()));
        planta.setGenerador(generador);
        planta.setUps(ups);

        return plantaRepository.save(planta);
    }

    @Override
    public List<Area> listarAreasPorPlanta(Integer plantaId) {
        if (plantaId == null || plantaId <= 0) {
            throw new BusinessValidationException(MSG_PLANTA_ID_OBLIGATORIO);
        }
        if (!plantaRepository.existsById(plantaId)) {
            throw new ResourceNotFoundException("Planta no encontrada con ID: " + plantaId);
        }
        return areaRepository.findByPlantaIdOrderByPrioridadAscNombreAsc(plantaId);
    }

    @Override
    @Transactional
    public Area guardarArea(AreaRequest request) {
        validarDatosArea(request);

        Planta planta = buscarPlantaConEquipos(request.plantaId());
        String nombre = request.nombre().trim();

        if (areaRepository.existsByPlantaIdAndNombreIgnoreCase(planta.getId(), nombre)) {
            throw new BusinessValidationException(
                    "Ya existe un área registrada con el nombre '" + nombre + "' en esta planta.");
        }

        BigDecimal consumo = normalizarEscala(request.consumoKw());
        if (request.prioridad() == PrioridadArea.P1) {
            BigDecimal totalP1 = sumarConsumoP1Activo(planta.getId(), null).add(consumo);
            validarCapacidadGeneradorParaP1(totalP1, planta.getGenerador());
        }

        Area area = new Area();
        area.setPlanta(planta);
        area.setActivo(true);
        aplicarDatosArea(area, nombre, consumo, request);

        return areaRepository.save(area);
    }

    @Override
    @Transactional
    public Area actualizarArea(Integer areaId, AreaRequest request) {
        if (areaId == null || areaId <= 0) {
            throw new BusinessValidationException(MSG_AREA_ID_OBLIGATORIO);
        }
        validarDatosArea(request);

        Area existente = buscarArea(areaId);
        Integer plantaId = existente.getPlanta().getId();
        if (!plantaId.equals(request.plantaId())) {
            throw new BusinessValidationException("El área no pertenece a la planta seleccionada.");
        }

        Planta planta = buscarPlantaConEquipos(plantaId);
        String nombre = request.nombre().trim();

        if (areaRepository.existsByPlantaIdAndNombreIgnoreCaseAndIdNot(plantaId, nombre, areaId)) {
            throw new BusinessValidationException(
                    "Ya existe otra área registrada con el nombre '" + nombre + "' en esta planta.");
        }

        if (existente.isActivo()
                && existente.getPrioridad() == PrioridadArea.P1
                && request.prioridad() != PrioridadArea.P1) {
            validarMinimoUnAreaP1Activa(plantaId, areaId,
                    "La planta debe mantener al menos un área vital P1 activa.");
        }

        BigDecimal consumo = normalizarEscala(request.consumoKw());
        if (existente.isActivo() && request.prioridad() == PrioridadArea.P1) {
            BigDecimal totalP1 = sumarConsumoP1Activo(plantaId, areaId).add(consumo);
            validarCapacidadGeneradorParaP1(totalP1, planta.getGenerador());
        }

        aplicarDatosArea(existente, nombre, consumo, request);
        return areaRepository.save(existente);
    }

    @Override
    @Transactional
    public Area cambiarEstadoArea(Integer areaId, boolean activo) {
        if (areaId == null || areaId <= 0) {
            throw new BusinessValidationException(MSG_AREA_ID_OBLIGATORIO);
        }

        Area existente = buscarArea(areaId);
        if (existente.isActivo() == activo) {
            return existente;
        }

        Integer plantaId = existente.getPlanta().getId();
        if (!activo && existente.getPrioridad() == PrioridadArea.P1) {
            validarMinimoUnAreaP1Activa(plantaId, areaId,
                    "No se puede desactivar la última área vital P1 activa de la planta.");
        }

        if (activo && existente.getPrioridad() == PrioridadArea.P1) {
            Planta planta = buscarPlantaConEquipos(plantaId);
            BigDecimal totalP1 = sumarConsumoP1Activo(plantaId, areaId).add(existente.getConsumoKw());
            validarCapacidadGeneradorParaP1(totalP1, planta.getGenerador());
        }

        existente.setActivo(activo);
        return areaRepository.save(existente);
    }

    @Override
    @Transactional
    public void eliminarArea(Integer areaId) {
        if (areaId == null || areaId <= 0) {
            throw new BusinessValidationException(MSG_AREA_ID_OBLIGATORIO);
        }

        Area existente = buscarArea(areaId);
        if (existente.isActivo() && existente.getPrioridad() == PrioridadArea.P1) {
            validarMinimoUnAreaP1Activa(existente.getPlanta().getId(), areaId,
                    "No se puede eliminar la última área vital P1 activa de la planta.");
        }

        try {
            areaRepository.delete(existente);
            areaRepository.flush();
        } catch (DataIntegrityViolationException ex) {
            LOGGER.warn("No se pudo eliminar el area {} por referencias historicas", areaId, ex);
            throw new BusinessValidationException(
                    "No se puede eliminar el área porque tiene lecturas o planes asociados.");
        }
    }

    private Planta buscarPlantaPrincipal() {
        return plantaRepository.findFirstByOrderByIdAsc()
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe ninguna planta registrada en el sistema."));
    }

    private void validarDatosPlanta(Integer plantaId, PlantaConfigRequest request) {
        if (plantaId == null || plantaId <= 0) {
            throw new BusinessValidationException(MSG_PLANTA_ID_OBLIGATORIO);
        }
        if (request == null) {
            throw new BusinessValidationException("Los datos de configuración de la planta son obligatorios.");
        }
        validarNombre(request.nombre(), "nombre de la planta");
        if (request.ruc() == null || !PATRON_RUC.matcher(request.ruc().trim()).matches()) {
            throw new BusinessValidationException("El RUC debe contener exactamente 13 dígitos numéricos.");
        }
        if (request.capacidadTanqueGal() == null
                || request.capacidadTanqueGal().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessValidationException("La capacidad del tanque debe ser mayor que 0 galones.");
        }
        if (request.dieselActualGal() == null
                || request.dieselActualGal().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessValidationException("El nivel actual de diésel debe ser mayor o igual a 0 galones.");
        }
        if (request.dieselActualGal().compareTo(request.capacidadTanqueGal()) > 0) {
            throw new BusinessValidationException(
                    "El diésel actual no puede superar la capacidad máxima del tanque.");
        }
        if (request.generadorId() == null || request.generadorId() <= 0) {
            throw new BusinessValidationException("Debe seleccionar un generador válido del catálogo.");
        }
    }

    private void validarDatosArea(AreaRequest request) {
        if (request == null) {
            throw new BusinessValidationException("Los datos del área son obligatorios.");
        }
        if (request.plantaId() == null || request.plantaId() <= 0) {
            throw new BusinessValidationException(MSG_PLANTA_ID_OBLIGATORIO);
        }
        validarNombre(request.nombre(), "nombre del área");
        if (request.consumoKw() == null || request.consumoKw().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessValidationException("El consumo del área debe ser mayor que 0 kW.");
        }
        if (request.prioridad() == null) {
            throw new BusinessValidationException("La prioridad del área (P1–P4) es obligatoria.");
        }
        if (request.esCadenaFrio() && request.prioridad() != PrioridadArea.P1) {
            throw new BusinessValidationException(
                    "Toda área de cadena de frío debe tener prioridad vital P1 (RNF-03).");
        }
    }

    private void validarNombre(String valor, String campo) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new BusinessValidationException("El " + campo + " es obligatorio.");
        }
        if (valor.trim().length() > MAX_LONGITUD_NOMBRE) {
            throw new BusinessValidationException(
                    "El " + campo + " no puede exceder " + MAX_LONGITUD_NOMBRE + " caracteres.");
        }
    }

    private void validarUnicidadPlanta(Integer plantaId, String nombre, String ruc) {
        if (plantaRepository.existsByNombreIgnoreCaseAndIdNot(nombre, plantaId)) {
            throw new BusinessValidationException(
                    "Ya existe otra planta registrada con el nombre '" + nombre + "'.");
        }
        if (plantaRepository.existsByRucAndIdNot(ruc, plantaId)) {
            throw new BusinessValidationException(
                    "Ya existe otra planta registrada con el RUC '" + ruc + "'.");
        }
    }

    private void validarMinimoUnAreaP1Activa(Integer plantaId, Integer areaExcluidaId, String mensaje) {
        long restantes = areaRepository.countByPlantaIdAndPrioridadAndActivoTrueAndIdNot(
                plantaId, PrioridadArea.P1, areaExcluidaId);
        if (restantes <= 0) {
            throw new BusinessValidationException(mensaje);
        }
    }

    private BigDecimal sumarConsumoP1Activo(Integer plantaId, Integer areaExcluidaId) {
        return areaRepository.findByPlantaIdAndPrioridadAndActivoTrue(plantaId, PrioridadArea.P1).stream()
                .filter(area -> areaExcluidaId == null || !areaExcluidaId.equals(area.getId()))
                .map(Area::getConsumoKw)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal sumarConsumoActivoPorPrioridad(List<Area> areas, PrioridadArea prioridad) {
        return areas.stream()
                .filter(Area::isActivo)
                .filter(area -> area.getPrioridad() == prioridad)
                .map(Area::getConsumoKw)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal calcularPorcentaje(BigDecimal parte, BigDecimal total) {
        if (total == null || total.signum() <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return parte.multiply(CIEN).divide(total, 2, RoundingMode.HALF_UP);
    }

    private String construirMensajeSobrecargaP1(BigDecimal sumaP1, Generador generador) {
        return "Sobrecarga vital P1: la suma de áreas P1 activas ("
                + normalizarEscala(sumaP1)
                + " kW) supera la potencia nominal del generador "
                + generador.getMarca() + " " + generador.getModelo()
                + " (" + normalizarEscala(generador.getPotenciaKw()) + " kW).";
    }

    private void validarCapacidadGeneradorParaP1(BigDecimal sumaP1, Generador generador) {
        if (sumaP1.compareTo(generador.getPotenciaKw()) > 0) {
            throw new BusinessValidationException(construirMensajeSobrecargaP1(sumaP1, generador));
        }
    }

    private Planta buscarPlantaConEquipos(Integer plantaId) {
        return plantaRepository.findWithEquiposById(plantaId)
                .orElseThrow(() -> new ResourceNotFoundException("Planta no encontrada con ID: " + plantaId));
    }

    private Area buscarArea(Integer areaId) {
        return areaRepository.findById(areaId)
                .orElseThrow(() -> new ResourceNotFoundException("Área no encontrada con ID: " + areaId));
    }

    private Generador buscarGenerador(Integer generadorId) {
        return generadorRepository.findById(generadorId)
                .orElseThrow(() -> new ResourceNotFoundException("Generador no encontrado con ID: " + generadorId));
    }

    private Ups buscarUps(Integer upsId) {
        return upsRepository.findById(upsId)
                .orElseThrow(() -> new ResourceNotFoundException("UPS no encontrada con ID: " + upsId));
    }

    private void aplicarDatosArea(Area area, String nombre, BigDecimal consumo, AreaRequest request) {
        area.setNombre(nombre);
        area.setConsumoKw(consumo);
        area.setPrioridad(request.prioridad());
        area.setEsCadenaFrio(request.esCadenaFrio());
    }

    private BigDecimal normalizarEscala(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_UP);
    }
}
