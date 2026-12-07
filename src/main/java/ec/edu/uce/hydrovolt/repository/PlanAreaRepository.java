package ec.edu.uce.hydrovolt.repository;

import ec.edu.uce.hydrovolt.model.PlanArea;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlanAreaRepository extends JpaRepository<PlanArea, Long> {

    List<PlanArea> findByPlanIdOrderByOrdenApagadoAsc(Long planId);
}
