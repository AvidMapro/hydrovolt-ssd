package ec.edu.uce.hydrovolt.repository;

import ec.edu.uce.hydrovolt.model.LecturaClimatica;
import ec.edu.uce.hydrovolt.model.enums.OrigenClimatico;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LecturaClimaticaRepository
        extends JpaRepository<LecturaClimatica, Long> {

    // Recupera el registro climatico mas reciente.
    Optional<LecturaClimatica>
            findTopByEmbalseIdOrderByFechaHoraDescIdDesc(
                    Integer embalseId
            );

    // Recupera hasta cinco registros del origen indicado.
    List<LecturaClimatica>
            findTop5ByEmbalseIdAndOrigenOrderByFechaHoraDescIdDesc(
                    Integer embalseId,
                    OrigenClimatico origen
            );

    // Recupera el historial climatico de forma paginada.
    Page<LecturaClimatica>
            findByEmbalseIdOrderByFechaHoraDescIdDesc(
                    Integer embalseId,
                    Pageable pageable
            );
}
