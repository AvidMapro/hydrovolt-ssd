package ec.edu.uce.hydrovolt.repository;

import ec.edu.uce.hydrovolt.model.Generador;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GeneradorRepository extends JpaRepository<Generador, Integer> {

    List<Generador> findAllByOrderByMarcaAscModeloAsc();

    boolean existsByMarcaIgnoreCaseAndModeloIgnoreCase(String marca, String modelo);

    boolean existsByMarcaIgnoreCaseAndModeloIgnoreCaseAndIdNot(String marca, String modelo, Integer id);
}
