package ec.edu.uce.hydrovolt.repository;

import ec.edu.uce.hydrovolt.model.Auditoria;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditoriaRepository extends JpaRepository<Auditoria, Long> {

    @EntityGraph(attributePaths = "usuario")
    Page<Auditoria> findAllByOrderByFechaHoraDesc(Pageable pageable);
}
