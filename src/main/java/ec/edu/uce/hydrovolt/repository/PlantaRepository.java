package ec.edu.uce.hydrovolt.repository;

import ec.edu.uce.hydrovolt.model.Planta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PlantaRepository extends JpaRepository<Planta, Integer> {

    Optional<Planta> findByRuc(String ruc);

    boolean existsByGeneradorId(Integer generadorId);

    boolean existsByUpsId(Integer upsId);
}
