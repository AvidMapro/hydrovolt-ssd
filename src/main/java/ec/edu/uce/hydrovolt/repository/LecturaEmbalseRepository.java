package ec.edu.uce.hydrovolt.repository;

import ec.edu.uce.hydrovolt.model.LecturaEmbalse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface LecturaEmbalseRepository extends JpaRepository<LecturaEmbalse, Long> {

    boolean existsByEmbalseIdAndFecha(Integer embalseId, LocalDate fecha);

    Optional<LecturaEmbalse> findTopByEmbalseIdOrderByFechaDesc(Integer embalseId);

    List<LecturaEmbalse> findTop5ByEmbalseIdOrderByFechaDesc(Integer embalseId);

    Page<LecturaEmbalse> findByEmbalseIdOrderByFechaDesc(Integer embalseId, Pageable pageable);
}
