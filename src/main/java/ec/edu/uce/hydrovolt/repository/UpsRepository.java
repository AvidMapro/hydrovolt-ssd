package ec.edu.uce.hydrovolt.repository;

import ec.edu.uce.hydrovolt.model.Ups;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UpsRepository extends JpaRepository<Ups, Integer> {

    boolean existsByMarcaIgnoreCaseAndModeloIgnoreCase(String marca, String modelo);
}
