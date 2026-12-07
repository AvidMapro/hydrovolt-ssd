package ec.edu.uce.hydrovolt.model;

import ec.edu.uce.hydrovolt.model.enums.ColorSemaforo;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "regla_semaforo")
public class ReglaSemaforo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_regla")
    private Integer id;

    @Enumerated(EnumType.STRING)
    @Column(name = "color", nullable = false, unique = true, length = 15)
    private ColorSemaforo color;

    @Column(name = "dias_min", nullable = false, precision = 5, scale = 2)
    private BigDecimal diasMin;

    @Column(name = "dias_max", precision = 5, scale = 2)
    private BigDecimal diasMax;

    @Column(name = "horas_corte_min", nullable = false)
    private Integer horasCorteMin;

    @Column(name = "horas_corte_max", nullable = false)
    private Integer horasCorteMax;

    public ReglaSemaforo() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public ColorSemaforo getColor() {
        return color;
    }

    public void setColor(ColorSemaforo color) {
        this.color = color;
    }

    public BigDecimal getDiasMin() {
        return diasMin;
    }

    public void setDiasMin(BigDecimal diasMin) {
        this.diasMin = diasMin;
    }

    public BigDecimal getDiasMax() {
        return diasMax;
    }

    public void setDiasMax(BigDecimal diasMax) {
        this.diasMax = diasMax;
    }

    public Integer getHorasCorteMin() {
        return horasCorteMin;
    }

    public void setHorasCorteMin(Integer horasCorteMin) {
        this.horasCorteMin = horasCorteMin;
    }

    public Integer getHorasCorteMax() {
        return horasCorteMax;
    }

    public void setHorasCorteMax(Integer horasCorteMax) {
        this.horasCorteMax = horasCorteMax;
    }
}
