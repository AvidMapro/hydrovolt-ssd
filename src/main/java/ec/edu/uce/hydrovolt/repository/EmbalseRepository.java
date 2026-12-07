package ec.edu.uce.hydrovolt.repository;

import ec.edu.uce.hydrovolt.model.Embalse;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EmbalseRepository extends JpaRepository<Embalse, Integer> {

    Optional<Embalse> findByNombreIgnoreCase(String nombre);
}
