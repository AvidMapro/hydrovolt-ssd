package ec.edu.uce.hydrovolt.repository;

import ec.edu.uce.hydrovolt.model.LecturaConsumoArea;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LecturaConsumoAreaRepository extends JpaRepository<LecturaConsumoArea, Long> {

    List<LecturaConsumoArea> findByLecturaConsumoId(Long lecturaConsumoId);
}
