package ec.edu.uce.hydrovolt.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "generador")
public class Generador {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_generador")
    private Integer id;

    @Column(name = "marca", nullable = false, length = 40)
    private String marca;

    @Column(name = "modelo", nullable = false, length = 60)
    private String modelo;

    @Column(name = "potencia_kw", nullable = false, precision = 8, scale = 2)
    private BigDecimal potenciaKw;

    @Column(name = "consumo_gal_kwh_50", nullable = false, precision = 5, scale = 4)
    private BigDecimal consumoGalKwh50;

    @Column(name = "consumo_gal_kwh_75", nullable = false, precision = 5, scale = 4)
    private BigDecimal consumoGalKwh75;

    @Column(name = "consumo_gal_kwh_100", nullable = false, precision = 5, scale = 4)
    private BigDecimal consumoGalKwh100;

    public Generador() {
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

    public BigDecimal getPotenciaKw() {
        return potenciaKw;
    }

    public void setPotenciaKw(BigDecimal potenciaKw) {
        this.potenciaKw = potenciaKw;
    }

    public BigDecimal getConsumoGalKwh50() {
        return consumoGalKwh50;
    }

    public void setConsumoGalKwh50(BigDecimal consumoGalKwh50) {
        this.consumoGalKwh50 = consumoGalKwh50;
    }

    public BigDecimal getConsumoGalKwh75() {
        return consumoGalKwh75;
    }

    public void setConsumoGalKwh75(BigDecimal consumoGalKwh75) {
        this.consumoGalKwh75 = consumoGalKwh75;
    }

    public BigDecimal getConsumoGalKwh100() {
        return consumoGalKwh100;
    }

    public void setConsumoGalKwh100(BigDecimal consumoGalKwh100) {
        this.consumoGalKwh100 = consumoGalKwh100;
    }
}
