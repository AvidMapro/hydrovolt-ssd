package ec.edu.uce.hydrovolt.repository;

import ec.edu.uce.hydrovolt.model.ReglaSemaforo;
import ec.edu.uce.hydrovolt.model.enums.ColorSemaforo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReglaSemaforoRepository extends JpaRepository<ReglaSemaforo, Integer> {

    Optional<ReglaSemaforo> findByColor(ColorSemaforo color);

    List<ReglaSemaforo> findAllByOrderByDiasMinDesc();
}
