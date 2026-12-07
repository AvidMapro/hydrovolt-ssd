package ec.edu.uce.hydrovolt.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "embalse")
public class Embalse {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_embalse")
    private Integer id;

    @Column(name = "nombre", nullable = false, unique = true, length = 60)
    private String nombre;

    @Column(name = "latitud", nullable = false, precision = 8, scale = 5)
    private BigDecimal latitud;

    @Column(name = "longitud", nullable = false, precision = 8, scale = 5)
    private BigDecimal longitud;

    @Column(name = "cota_minima_msnm", nullable = false, precision = 7, scale = 2)
    private BigDecimal cotaMinimaMsnm;

    @Column(name = "cota_maxima_msnm", nullable = false, precision = 7, scale = 2)
    private BigDecimal cotaMaximaMsnm;

    public Embalse() {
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

    public BigDecimal getLatitud() {
        return latitud;
    }

    public void setLatitud(BigDecimal latitud) {
        this.latitud = latitud;
    }

    public BigDecimal getLongitud() {
        return longitud;
    }

    public void setLongitud(BigDecimal longitud) {
        this.longitud = longitud;
    }

    public BigDecimal getCotaMinimaMsnm() {
        return cotaMinimaMsnm;
    }

    public void setCotaMinimaMsnm(BigDecimal cotaMinimaMsnm) {
        this.cotaMinimaMsnm = cotaMinimaMsnm;
    }

    public BigDecimal getCotaMaximaMsnm() {
        return cotaMaximaMsnm;
    }

    public void setCotaMaximaMsnm(BigDecimal cotaMaximaMsnm) {
        this.cotaMaximaMsnm = cotaMaximaMsnm;
    }
}
