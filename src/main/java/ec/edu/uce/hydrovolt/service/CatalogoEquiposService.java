package ec.edu.uce.hydrovolt.service;

import ec.edu.uce.hydrovolt.dto.catalogo.GeneradorRequest;
import ec.edu.uce.hydrovolt.dto.catalogo.UpsRequest;
import ec.edu.uce.hydrovolt.model.Generador;
import ec.edu.uce.hydrovolt.model.Ups;

import java.util.List;

public interface CatalogoEquiposService {

    List<Generador> listarGeneradores();

    Generador crearGenerador(GeneradorRequest request);

    void eliminarGenerador(Integer generadorId);

    List<Ups> listarUps();

    Ups crearUps(UpsRequest request);

    void eliminarUps(Integer upsId);
}
