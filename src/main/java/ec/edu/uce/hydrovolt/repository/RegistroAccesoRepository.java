package ec.edu.uce.hydrovolt.repository;

import ec.edu.uce.hydrovolt.model.RegistroAcceso;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RegistroAccesoRepository extends JpaRepository<RegistroAcceso, Long> {

    Page<RegistroAcceso> findAllByOrderByFechaHoraDesc(Pageable pageable);
}
