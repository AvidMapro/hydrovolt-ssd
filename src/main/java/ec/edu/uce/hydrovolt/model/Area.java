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
@Table(name = "area")
public class Area {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_area")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_planta", nullable = false)
    private Planta planta;

    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    @Column(name = "consumo_kw", nullable = false, precision = 8, scale = 2)
    private BigDecimal consumoKw;

    @Enumerated(EnumType.STRING)
    @Column(name = "prioridad", nullable = false, length = 2)
    private PrioridadArea prioridad;

    @Column(name = "es_cadena_frio", nullable = false)
    private boolean esCadenaFrio;

    @Column(name = "activo", nullable = false)
    private boolean activo = true;

    public Area() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Planta getPlanta() {
        return planta;
    }

    public void setPlanta(Planta planta) {
        this.planta = planta;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public BigDecimal getConsumoKw() {
        return consumoKw;
    }

    public void setConsumoKw(BigDecimal consumoKw) {
        this.consumoKw = consumoKw;
    }

    public PrioridadArea getPrioridad() {
        return prioridad;
    }

    public void setPrioridad(PrioridadArea prioridad) {
        this.prioridad = prioridad;
    }

    public boolean isEsCadenaFrio() {
        return esCadenaFrio;
    }

    public void setEsCadenaFrio(boolean esCadenaFrio) {
        this.esCadenaFrio = esCadenaFrio;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }
}
