package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.catalogo.GeneradorRequest;
import ec.edu.uce.hydrovolt.dto.catalogo.UpsRequest;
import ec.edu.uce.hydrovolt.model.Generador;
import ec.edu.uce.hydrovolt.model.Ups;
import ec.edu.uce.hydrovolt.repository.GeneradorRepository;
import ec.edu.uce.hydrovolt.repository.PlantaRepository;
import ec.edu.uce.hydrovolt.repository.UpsRepository;
import ec.edu.uce.hydrovolt.service.CatalogoEquiposService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CatalogoEquiposServiceImpl implements CatalogoEquiposService {

    private static final String TODO_MSG = "TODO Sprint 1";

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
        throw new UnsupportedOperationException(TODO_MSG);
    }

    @Override
    public Generador crearGenerador(GeneradorRequest request) {
        throw new UnsupportedOperationException(TODO_MSG);
    }

    @Override
    public void eliminarGenerador(Integer generadorId) {
        throw new UnsupportedOperationException(TODO_MSG);
    }

    @Override
    public List<Ups> listarUps() {
        throw new UnsupportedOperationException(TODO_MSG);
    }

    @Override
    public Ups crearUps(UpsRequest request) {
        throw new UnsupportedOperationException(TODO_MSG);
    }

    @Override
    public void eliminarUps(Integer upsId) {
        throw new UnsupportedOperationException(TODO_MSG);
    }
}
