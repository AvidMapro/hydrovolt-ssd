package ec.edu.uce.hydrovolt.model;

import ec.edu.uce.hydrovolt.model.enums.OrigenClimatico;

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

/**
 * Representa un registro del pronostico climatico
 * asociado a un embalse.
 */
@Entity
@Table(name = "lectura_climatica")
public class LecturaClimatica {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_lectura_climatica")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_embalse", nullable = false)
    private Embalse embalse;

    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    @Column(name = "fecha_origen_mas_antigua")
    private LocalDateTime fechaOrigenMasAntigua;

    @Column(name = "lluvia_7d_mm", nullable = false,
            precision = 7, scale = 2)
    private BigDecimal lluvia7dMm;

    @Column(name = "estimada", nullable = false)
    private boolean estimada;

    @Enumerated(EnumType.STRING)
    @Column(name = "origen", nullable = false, length = 25)
    private OrigenClimatico origen;

    public LecturaClimatica() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Embalse getEmbalse() {
        return embalse;
    }

    public void setEmbalse(Embalse embalse) {
        this.embalse = embalse;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public void setFechaHora(LocalDateTime fechaHora) {
        this.fechaHora = fechaHora;
    }

    public BigDecimal getLluvia7dMm() {
        return lluvia7dMm;
    }

    public void setLluvia7dMm(BigDecimal lluvia7dMm) {
        this.lluvia7dMm = lluvia7dMm;
    }

    public boolean isEstimada() {
        return estimada;
    }

    public void setEstimada(boolean estimada) {
        this.estimada = estimada;
    }

    public OrigenClimatico getOrigen() {
        return origen;
    }

    public void setOrigen(OrigenClimatico origen) {
        this.origen = origen;
    }

    public LocalDateTime getFechaOrigenMasAntigua() {
        return fechaOrigenMasAntigua;
    }

    public void setFechaOrigenMasAntigua(LocalDateTime fechaOrigenMasAntigua) {
        this.fechaOrigenMasAntigua = fechaOrigenMasAntigua;
    }
}
