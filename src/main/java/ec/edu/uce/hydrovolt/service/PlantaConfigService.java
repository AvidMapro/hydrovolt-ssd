package ec.edu.uce.hydrovolt.service;

import ec.edu.uce.hydrovolt.dto.planta.AreaRequest;
import ec.edu.uce.hydrovolt.dto.planta.PlantaConfigRequest;
import ec.edu.uce.hydrovolt.dto.planta.PlantaResumenDto;
import ec.edu.uce.hydrovolt.model.Area;
import ec.edu.uce.hydrovolt.model.Planta;

import java.util.List;

public interface PlantaConfigService {

    Planta obtenerPlantaPrincipal();

    PlantaResumenDto obtenerResumenPlanta();

    Planta actualizarPlanta(Integer plantaId, PlantaConfigRequest request);

    List<Area> listarAreasPorPlanta(Integer plantaId);

    Area guardarArea(AreaRequest request);

    Area actualizarArea(Integer areaId, AreaRequest request);

    Area cambiarEstadoArea(Integer areaId, boolean activo);

    void eliminarArea(Integer areaId);
}
