package ec.edu.uce.hydrovolt.repository;

import ec.edu.uce.hydrovolt.model.LecturaConsumo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Optional;

public interface LecturaConsumoRepository extends JpaRepository<LecturaConsumo, Long> {

    boolean existsByPlantaIdAndFechaHora(Integer plantaId, LocalDateTime fechaHora);

    Optional<LecturaConsumo> findTopByPlantaIdOrderByFechaHoraDesc(Integer plantaId);

    Page<LecturaConsumo> findByPlantaIdOrderByFechaHoraDesc(Integer plantaId, Pageable pageable);
}
