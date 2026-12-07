package ec.edu.uce.hydrovolt.repository;

import ec.edu.uce.hydrovolt.model.PlanApagado;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;

public interface PlanApagadoRepository extends JpaRepository<PlanApagado, Long> {

    Page<PlanApagado> findByPlantaIdOrderByFechaHoraDesc(Integer plantaId, Pageable pageable);

    Page<PlanApagado> findByPlantaIdAndFechaHoraBetweenOrderByFechaHoraDesc(
            Integer plantaId, LocalDateTime inicio, LocalDateTime fin, Pageable pageable);
}
