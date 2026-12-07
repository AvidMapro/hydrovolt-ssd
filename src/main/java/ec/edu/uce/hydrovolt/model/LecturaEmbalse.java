package ec.edu.uce.hydrovolt.model;

import ec.edu.uce.hydrovolt.model.enums.ColorSemaforo;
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
import java.time.LocalDate;

@Entity
@Table(name = "lectura_embalse")
public class LecturaEmbalse {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_lectura")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_embalse", nullable = false)
    private Embalse embalse;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_regla", nullable = false)
    private ReglaSemaforo regla;

    @Column(name = "fecha", nullable = false)
    private LocalDate fecha;

    @Column(name = "cota_msnm", nullable = false, precision = 7, scale = 2)
    private BigDecimal cotaMsnm;

    @Column(name = "caudal_entrada_m3s", nullable = false, precision = 8, scale = 2)
    private BigDecimal caudalEntradaM3s;

    @Column(name = "caudal_salida_m3s", nullable = false, precision = 8, scale = 2)
    private BigDecimal caudalSalidaM3s;

    @Column(name = "agua_util_hm3", nullable = false, precision = 10, scale = 3)
    private BigDecimal aguaUtilHm3;

    @Column(name = "perdida_diaria_hm3", nullable = false, precision = 8, scale = 4)
    private BigDecimal perdidaDiariaHm3;

    @Column(name = "dias_reserva", nullable = false, precision = 6, scale = 2)
    private BigDecimal diasReserva;

    @Column(name = "lluvia_7d_mm", nullable = false, precision = 7, scale = 2)
    private BigDecimal lluvia7dMm;

    @Column(name = "lluvia_estimada", nullable = false)
    private boolean lluviaEstimada;

    @Enumerated(EnumType.STRING)
    @Column(name = "color_semaforo", nullable = false, length = 15)
    private ColorSemaforo colorSemaforo;

    public LecturaEmbalse() {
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

    public ReglaSemaforo getRegla() {
        return regla;
    }

    public void setRegla(ReglaSemaforo regla) {
        this.regla = regla;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public BigDecimal getCotaMsnm() {
        return cotaMsnm;
    }

    public void setCotaMsnm(BigDecimal cotaMsnm) {
        this.cotaMsnm = cotaMsnm;
    }

    public BigDecimal getCaudalEntradaM3s() {
        return caudalEntradaM3s;
    }

    public void setCaudalEntradaM3s(BigDecimal caudalEntradaM3s) {
        this.caudalEntradaM3s = caudalEntradaM3s;
    }

    public BigDecimal getCaudalSalidaM3s() {
        return caudalSalidaM3s;
    }

    public void setCaudalSalidaM3s(BigDecimal caudalSalidaM3s) {
        this.caudalSalidaM3s = caudalSalidaM3s;
    }

    public BigDecimal getAguaUtilHm3() {
        return aguaUtilHm3;
    }

    public void setAguaUtilHm3(BigDecimal aguaUtilHm3) {
        this.aguaUtilHm3 = aguaUtilHm3;
    }

    public BigDecimal getPerdidaDiariaHm3() {
        return perdidaDiariaHm3;
    }

    public void setPerdidaDiariaHm3(BigDecimal perdidaDiariaHm3) {
        this.perdidaDiariaHm3 = perdidaDiariaHm3;
    }

    public BigDecimal getDiasReserva() {
        return diasReserva;
    }

    public void setDiasReserva(BigDecimal diasReserva) {
        this.diasReserva = diasReserva;
    }

    public BigDecimal getLluvia7dMm() {
        return lluvia7dMm;
    }

    public void setLluvia7dMm(BigDecimal lluvia7dMm) {
        this.lluvia7dMm = lluvia7dMm;
    }

    public boolean isLluviaEstimada() {
        return lluviaEstimada;
    }

    public void setLluviaEstimada(boolean lluviaEstimada) {
        this.lluviaEstimada = lluviaEstimada;
    }

    public ColorSemaforo getColorSemaforo() {
        return colorSemaforo;
    }

    public void setColorSemaforo(ColorSemaforo colorSemaforo) {
        this.colorSemaforo = colorSemaforo;
    }
}
