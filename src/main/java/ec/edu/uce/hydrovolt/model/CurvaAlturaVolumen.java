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
@Table(name = "curva_altura_volumen")
public class CurvaAlturaVolumen {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_curva")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_embalse", nullable = false)
    private Embalse embalse;

    @Column(name = "cota_msnm", nullable = false, precision = 7, scale = 2)
    private BigDecimal cotaMsnm;

    @Column(name = "volumen_hm3", nullable = false, precision = 10, scale = 3)
    private BigDecimal volumenHm3;

    public CurvaAlturaVolumen() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Embalse getEmbalse() {
        return embalse;
    }

    public void setEmbalse(Embalse embalse) {
        this.embalse = embalse;
    }

    public BigDecimal getCotaMsnm() {
        return cotaMsnm;
    }

    public void setCotaMsnm(BigDecimal cotaMsnm) {
        this.cotaMsnm = cotaMsnm;
    }

    public BigDecimal getVolumenHm3() {
        return volumenHm3;
    }

    public void setVolumenHm3(BigDecimal volumenHm3) {
        this.volumenHm3 = volumenHm3;
    }
}
