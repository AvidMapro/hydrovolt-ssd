package ec.edu.uce.hydrovolt.repository;

import ec.edu.uce.hydrovolt.model.AnomaliaLectura;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnomaliaLecturaRepository extends JpaRepository<AnomaliaLectura, Long> {

    Page<AnomaliaLectura> findAllByOrderByFechaHoraDesc(Pageable pageable);
}
