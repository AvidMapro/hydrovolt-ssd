package ec.edu.uce.hydrovolt.repository;

import ec.edu.uce.hydrovolt.model.ReglaSemaforo;
import ec.edu.uce.hydrovolt.model.enums.ColorSemaforo;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ReglaSemaforoRepository
        extends JpaRepository<ReglaSemaforo, Integer> {

    Optional<ReglaSemaforo> findByColor(ColorSemaforo color);

    List<ReglaSemaforo> findAllByOrderByDiasMinDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM ReglaSemaforo r ORDER BY r.id")
    List<ReglaSemaforo> buscarReglasParaActualizar();
}