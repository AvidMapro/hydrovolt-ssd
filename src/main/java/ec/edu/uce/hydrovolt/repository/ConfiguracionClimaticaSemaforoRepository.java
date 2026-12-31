package ec.edu.uce.hydrovolt.repository;

import ec.edu.uce.hydrovolt.model.ConfiguracionClimaticaSemaforo;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConfiguracionClimaticaSemaforoRepository
        extends JpaRepository<ConfiguracionClimaticaSemaforo, Integer> {
}