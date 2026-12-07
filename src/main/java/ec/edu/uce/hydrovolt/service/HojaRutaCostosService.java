package ec.edu.uce.hydrovolt.service;

import ec.edu.uce.hydrovolt.dto.simulacion.HojaRutaDto;

public interface HojaRutaCostosService {

    HojaRutaDto generarHojaRuta(Long planId);
}
