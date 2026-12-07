package ec.edu.uce.hydrovolt.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "ups")
public class Ups {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_ups")
    private Integer id;

    @Column(name = "marca", nullable = false, length = 40)
    private String marca;

    @Column(name = "modelo", nullable = false, length = 60)
    private String modelo;

    @Column(name = "capacidad_wh", nullable = false, precision = 10, scale = 2)
    private BigDecimal capacidadWh;

    @Column(name = "eficiencia", nullable = false, precision = 3, scale = 2)
    private BigDecimal eficiencia;

    public Ups() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getMarca() {
        return marca;
    }

    public void setMarca(String marca) {
        this.marca = marca;
    }

    public String getModelo() {
        return modelo;
    }

    public void setModelo(String modelo) {
        this.modelo = modelo;
    }

    public BigDecimal getCapacidadWh() {
        return capacidadWh;
    }

    public void setCapacidadWh(BigDecimal capacidadWh) {
        this.capacidadWh = capacidadWh;
    }

    public BigDecimal getEficiencia() {
        return eficiencia;
    }

    public void setEficiencia(BigDecimal eficiencia) {
        this.eficiencia = eficiencia;
    }
}
