package ec.edu.uce.hydrovolt.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "configuracion_climatica_semaforo")
public class ConfiguracionClimaticaSemaforo {

    @Id
    @Column(name = "id_configuracion")
    private Integer id;

    @Column(
            name = "lluvia_baja_umbral_mm",
            nullable = false,
            precision = 7,
            scale = 2
    )
    private BigDecimal lluviaBajaUmbralMm;

    @Column(
            name = "lluvia_alta_umbral_mm",
            nullable = false,
            precision = 7,
            scale = 2
    )
    private BigDecimal lluviaAltaUmbralMm;

    @Column(name = "vigencia_hidraulica_dias", nullable = false)
    private Integer vigenciaHidraulicaDias;

    @Column(name = "vigencia_climatica_horas", nullable = false)
    private Integer vigenciaClimaticaHoras;

    public ConfiguracionClimaticaSemaforo() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public BigDecimal getLluviaBajaUmbralMm() {
        return lluviaBajaUmbralMm;
    }

    public void setLluviaBajaUmbralMm(BigDecimal lluviaBajaUmbralMm) {
        this.lluviaBajaUmbralMm = lluviaBajaUmbralMm;
    }

    public BigDecimal getLluviaAltaUmbralMm() {
        return lluviaAltaUmbralMm;
    }

    public void setLluviaAltaUmbralMm(BigDecimal lluviaAltaUmbralMm) {
        this.lluviaAltaUmbralMm = lluviaAltaUmbralMm;
    }

    public Integer getVigenciaHidraulicaDias() {
        return vigenciaHidraulicaDias;
    }

    public void setVigenciaHidraulicaDias(Integer vigenciaHidraulicaDias) {
        this.vigenciaHidraulicaDias = vigenciaHidraulicaDias;
    }

    public Integer getVigenciaClimaticaHoras() {
        return vigenciaClimaticaHoras;
    }

    public void setVigenciaClimaticaHoras(Integer vigenciaClimaticaHoras) {
        this.vigenciaClimaticaHoras = vigenciaClimaticaHoras;
    }
}