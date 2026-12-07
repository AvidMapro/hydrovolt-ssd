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
@Table(name = "planta")
public class Planta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_planta")
    private Integer id;

    @Column(name = "nombre", nullable = false, unique = true, length = 100)
    private String nombre;

    @Column(name = "ruc", nullable = false, unique = true, length = 13)
    private String ruc;

    @Column(name = "capacidad_tanque_gal", nullable = false, precision = 10, scale = 2)
    private BigDecimal capacidadTanqueGal;

    @Column(name = "diesel_actual_gal", nullable = false, precision = 10, scale = 2)
    private BigDecimal dieselActualGal;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_generador", nullable = false)
    private Generador generador;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ups")
    private Ups ups;

    public Planta() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getRuc() {
        return ruc;
    }

    public void setRuc(String ruc) {
        this.ruc = ruc;
    }

    public BigDecimal getCapacidadTanqueGal() {
        return capacidadTanqueGal;
    }

    public void setCapacidadTanqueGal(BigDecimal capacidadTanqueGal) {
        this.capacidadTanqueGal = capacidadTanqueGal;
    }

    public BigDecimal getDieselActualGal() {
        return dieselActualGal;
    }

    public void setDieselActualGal(BigDecimal dieselActualGal) {
        this.dieselActualGal = dieselActualGal;
    }

    public Generador getGenerador() {
        return generador;
    }

    public void setGenerador(Generador generador) {
        this.generador = generador;
    }

    public Ups getUps() {
        return ups;
    }

    public void setUps(Ups ups) {
        this.ups = ups;
    }
}
