package ec.edu.uce.hydrovolt.model;

import ec.edu.uce.hydrovolt.model.enums.PrioridadArea;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "plan_area")
public class PlanArea {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_plan_area")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_plan", nullable = false)
    private PlanApagado plan;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_area", nullable = false)
    private Area area;

    @Enumerated(EnumType.STRING)
    @Column(name = "prioridad_al_simular", nullable = false, length = 2)
    private PrioridadArea prioridadAlSimular;

    @Column(name = "consumo_kw_al_simular", nullable = false, precision = 8, scale = 2)
    private BigDecimal consumoKwAlSimular;

    @Column(name = "apagada", nullable = false)
    private boolean apagada;

    @Column(name = "orden_apagado")
    private Integer ordenApagado;

    @Column(name = "requiere_aprobacion", nullable = false)
    private boolean requiereAprobacion;

    @Column(name = "aprobada")
    private Boolean aprobada;

    public PlanArea() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public PlanApagado getPlan() {
        return plan;
    }

    public void setPlan(PlanApagado plan) {
        this.plan = plan;
    }

    public Area getArea() {
        return area;
    }

    public void setArea(Area area) {
        this.area = area;
    }

    public PrioridadArea getPrioridadAlSimular() {
        return prioridadAlSimular;
    }

    public void setPrioridadAlSimular(PrioridadArea prioridadAlSimular) {
        this.prioridadAlSimular = prioridadAlSimular;
    }

    public BigDecimal getConsumoKwAlSimular() {
        return consumoKwAlSimular;
    }

    public void setConsumoKwAlSimular(BigDecimal consumoKwAlSimular) {
        this.consumoKwAlSimular = consumoKwAlSimular;
    }

    public boolean isApagada() {
        return apagada;
    }

    public void setApagada(boolean apagada) {
        this.apagada = apagada;
    }

    public Integer getOrdenApagado() {
        return ordenApagado;
    }

    public void setOrdenApagado(Integer ordenApagado) {
        this.ordenApagado = ordenApagado;
    }

    public boolean isRequiereAprobacion() {
        return requiereAprobacion;
    }

    public void setRequiereAprobacion(boolean requiereAprobacion) {
        this.requiereAprobacion = requiereAprobacion;
    }

    public Boolean getAprobada() {
        return aprobada;
    }

    public void setAprobada(Boolean aprobada) {
        this.aprobada = aprobada;
    }
}
