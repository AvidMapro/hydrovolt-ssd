package ec.edu.uce.hydrovolt.repository;

import ec.edu.uce.hydrovolt.model.OrdenDiesel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrdenDieselRepository extends JpaRepository<OrdenDiesel, Long> {

    List<OrdenDiesel> findByPlanIdOrderByFechaHoraDesc(Long planId);
}
