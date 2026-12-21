package ec.edu.uce.hydrovolt.repository;

import ec.edu.uce.hydrovolt.model.Planta;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PlantaRepository extends JpaRepository<Planta, Integer> {

    Optional<Planta> findByRuc(String ruc);

    @EntityGraph(attributePaths = {"generador", "ups"})
    Optional<Planta> findFirstByOrderByIdAsc();

    @EntityGraph(attributePaths = {"generador", "ups"})
    Optional<Planta> findWithEquiposById(Integer id);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Integer id);

    boolean existsByRucAndIdNot(String ruc, Integer id);

    boolean existsByGeneradorId(Integer generadorId);

    boolean existsByUpsId(Integer upsId);
}
