package ec.edu.uce.hydrovolt.repository;

import ec.edu.uce.hydrovolt.model.Generador;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GeneradorRepository extends JpaRepository<Generador, Integer> {

    boolean existsByMarcaIgnoreCaseAndModeloIgnoreCase(String marca, String modelo);
}
