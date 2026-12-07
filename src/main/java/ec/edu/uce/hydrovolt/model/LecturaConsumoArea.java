package ec.edu.uce.hydrovolt.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "lectura_consumo_area")
public class LecturaConsumoArea {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_detalle")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_lectura_consumo", nullable = false)
    private LecturaConsumo lecturaConsumo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_area", nullable = false)
    private Area area;

    @Column(name = "consumo_kw", nullable = false, precision = 8, scale = 2)
    private BigDecimal consumoKw;

    @Column(name = "factor_potencia", precision = 3, scale = 2)
    private BigDecimal factorPotencia;

    public LecturaConsumoArea() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LecturaConsumo getLecturaConsumo() {
        return lecturaConsumo;
    }

    public void setLecturaConsumo(LecturaConsumo lecturaConsumo) {
        this.lecturaConsumo = lecturaConsumo;
    }

    public Area getArea() {
        return area;
    }

    public void setArea(Area area) {
        this.area = area;
    }

    public BigDecimal getConsumoKw() {
        return consumoKw;
    }

    public void setConsumoKw(BigDecimal consumoKw) {
        this.consumoKw = consumoKw;
    }

    public BigDecimal getFactorPotencia() {
        return factorPotencia;
    }

    public void setFactorPotencia(BigDecimal factorPotencia) {
        this.factorPotencia = factorPotencia;
    }
}
