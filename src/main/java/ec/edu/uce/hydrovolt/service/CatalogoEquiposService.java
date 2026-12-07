package ec.edu.uce.hydrovolt.service;

import ec.edu.uce.hydrovolt.dto.catalogo.GeneradorRequest;
import ec.edu.uce.hydrovolt.dto.catalogo.UpsRequest;
import ec.edu.uce.hydrovolt.model.Generador;
import ec.edu.uce.hydrovolt.model.Ups;

import java.util.List;

public interface CatalogoEquiposService {

    List<Generador> listarGeneradores();

    Generador obtenerGenerador(Integer generadorId);

    Generador crearGenerador(GeneradorRequest request);

    Generador actualizarGenerador(Integer generadorId, GeneradorRequest request);

    void eliminarGenerador(Integer generadorId);

    List<Ups> listarUps();

    Ups obtenerUps(Integer upsId);

    Ups crearUps(UpsRequest request);

    Ups actualizarUps(Integer upsId, UpsRequest request);

    void eliminarUps(Integer upsId);
}
