package ec.edu.uce.hydrovolt;

import ec.edu.uce.hydrovolt.model.Area;
import ec.edu.uce.hydrovolt.model.Planta;
import ec.edu.uce.hydrovolt.repository.AreaRepository;
import ec.edu.uce.hydrovolt.repository.EmbalseRepository;
import ec.edu.uce.hydrovolt.repository.GeneradorRepository;
import ec.edu.uce.hydrovolt.repository.PlantaRepository;
import ec.edu.uce.hydrovolt.repository.ReglaSemaforoRepository;
import ec.edu.uce.hydrovolt.repository.UpsRepository;
import ec.edu.uce.hydrovolt.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class HydroVoltApplicationTests {

    @Autowired
    private EmbalseRepository embalseRepository;

    @Autowired
    private ReglaSemaforoRepository reglaSemaforoRepository;

    @Autowired
    private GeneradorRepository generadorRepository;

    @Autowired
    private UpsRepository upsRepository;

    @Autowired
    private PlantaRepository plantaRepository;

    @Autowired
    private AreaRepository areaRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Test
    void contextLoadsAndFlywaySeedIsValid() {
        assertThat(embalseRepository.count()).isEqualTo(2);
        assertThat(reglaSemaforoRepository.count()).isEqualTo(4);
        assertThat(generadorRepository.count()).isEqualTo(3);
        assertThat(upsRepository.count()).isEqualTo(2);
        assertThat(plantaRepository.count()).isEqualTo(1);
        assertThat(usuarioRepository.count()).isEqualTo(2);

        Planta planta = plantaRepository.findByRuc("1799999999001").orElseThrow();
        assertThat(planta.getNombre()).isEqualTo("Planta Agroindustrial Lácteos del Pichincha S.A.");
        assertThat(planta.getDieselActualGal()).isEqualByComparingTo("120.00");

        List<Area> areas = areaRepository.findByPlantaIdOrderByPrioridadAscNombreAsc(planta.getId());
        assertThat(areas).hasSize(9);

        BigDecimal totalKw = areas.stream()
                .map(Area::getConsumoKw)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(totalKw).isEqualByComparingTo("180.00");
    }
}
