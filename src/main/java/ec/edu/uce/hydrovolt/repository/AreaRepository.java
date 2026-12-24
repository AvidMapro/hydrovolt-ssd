package ec.edu.uce.hydrovolt.repository;

import ec.edu.uce.hydrovolt.model.Area;
import ec.edu.uce.hydrovolt.model.enums.PrioridadArea;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AreaRepository extends JpaRepository<Area, Integer> {

    List<Area> findByPlantaIdOrderByPrioridadAscNombreAsc(Integer plantaId);

    List<Area> findByPlantaIdAndPrioridad(Integer plantaId, PrioridadArea prioridad);

    List<Area> findByPlantaIdAndPrioridadAndActivoTrue(Integer plantaId, PrioridadArea prioridad);

    boolean existsByPlantaIdAndNombreIgnoreCase(Integer plantaId, String nombre);

    boolean existsByPlantaIdAndNombreIgnoreCaseAndIdNot(Integer plantaId, String nombre, Integer id);

    long countByPlantaIdAndPrioridadAndIdNot(Integer plantaId, PrioridadArea prioridad, Integer id);

    long countByPlantaIdAndPrioridadAndActivoTrueAndIdNot(Integer plantaId, PrioridadArea prioridad, Integer id);
}
