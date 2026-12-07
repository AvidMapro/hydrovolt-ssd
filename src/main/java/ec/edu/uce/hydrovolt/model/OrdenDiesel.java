package ec.edu.uce.hydrovolt.model;

import ec.edu.uce.hydrovolt.model.enums.EstadoPago;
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
import java.time.LocalDateTime;

@Entity
@Table(name = "orden_diesel")
public class OrdenDiesel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_orden")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_plan", nullable = false)
    private PlanApagado plan;

    @Column(name = "cantidad_gal", nullable = false, precision = 10, scale = 2)
    private BigDecimal cantidadGal;

    @Column(name = "valor_usd", nullable = false, precision = 10, scale = 2)
    private BigDecimal valorUsd;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_pago", nullable = false, length = 20)
    private EstadoPago estadoPago;

    @Column(name = "codigo_autorizacion", length = 40)
    private String codigoAutorizacion;

    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    public OrdenDiesel() {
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

    public BigDecimal getCantidadGal() {
        return cantidadGal;
    }

    public void setCantidadGal(BigDecimal cantidadGal) {
        this.cantidadGal = cantidadGal;
    }

    public BigDecimal getValorUsd() {
        return valorUsd;
    }

    public void setValorUsd(BigDecimal valorUsd) {
        this.valorUsd = valorUsd;
    }

    public EstadoPago getEstadoPago() {
        return estadoPago;
    }

    public void setEstadoPago(EstadoPago estadoPago) {
        this.estadoPago = estadoPago;
    }

    public String getCodigoAutorizacion() {
        return codigoAutorizacion;
    }

    public void setCodigoAutorizacion(String codigoAutorizacion) {
        this.codigoAutorizacion = codigoAutorizacion;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public void setFechaHora(LocalDateTime fechaHora) {
        this.fechaHora = fechaHora;
    }
}
