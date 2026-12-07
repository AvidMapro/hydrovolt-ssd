package ec.edu.uce.hydrovolt.repository;

import ec.edu.uce.hydrovolt.model.Ups;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UpsRepository extends JpaRepository<Ups, Integer> {

    List<Ups> findAllByOrderByMarcaAscModeloAsc();

    boolean existsByMarcaIgnoreCaseAndModeloIgnoreCase(String marca, String modelo);

    boolean existsByMarcaIgnoreCaseAndModeloIgnoreCaseAndIdNot(String marca, String modelo, Integer id);
}
