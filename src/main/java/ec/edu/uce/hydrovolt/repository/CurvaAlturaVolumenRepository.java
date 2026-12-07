package ec.edu.uce.hydrovolt.repository;

import ec.edu.uce.hydrovolt.model.CurvaAlturaVolumen;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CurvaAlturaVolumenRepository extends JpaRepository<CurvaAlturaVolumen, Integer> {

    List<CurvaAlturaVolumen> findByEmbalseIdOrderByCotaMsnmAsc(Integer embalseId);
}
