package ec.edu.uce.hydrovolt.model;

import ec.edu.uce.hydrovolt.model.enums.EstadoPlan;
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
@Table(name = "plan_apagado")
public class PlanApagado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_plan")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_planta", nullable = false)
    private Planta planta;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    @Column(name = "fecha_hora", nullable = false)
    private LocalDateTime fechaHora;

    @Column(name = "inicio_corte", nullable = false)
    private LocalDateTime inicioCorte;

    @Column(name = "horas_corte", nullable = false)
    private Integer horasCorte;

    @Column(name = "consumo_total_kw", nullable = false, precision = 8, scale = 2)
    private BigDecimal consumoTotalKw;

    @Column(name = "autonomia_inicial_h", nullable = false, precision = 8, scale = 2)
    private BigDecimal autonomiaInicialH;

    @Column(name = "autonomia_final_h", nullable = false, precision = 8, scale = 2)
    private BigDecimal autonomiaFinalH;

    @Column(name = "autonomia_bateria_min", precision = 8, scale = 1)
    private BigDecimal autonomiaBateriaMin;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 30)
    private EstadoPlan estado;

    @Column(name = "hora_agotamiento")
    private LocalDateTime horaAgotamiento;

    @Column(name = "tarifa_kwh", nullable = false, precision = 8, scale = 4)
    private BigDecimal tarifaKwh;

    @Column(name = "precio_galon", nullable = false, precision = 8, scale = 2)
    private BigDecimal precioGalon;

    @Column(name = "costo_diesel", precision = 10, scale = 2)
    private BigDecimal costoDiesel;

    @Column(name = "costo_red", precision = 10, scale = 2)
    private BigDecimal costoRed;

    @Column(name = "galones_ahorrados", precision = 10, scale = 2)
    private BigDecimal galonesAhorrados;

    @Column(name = "diesel_restante_gal", nullable = false, precision = 10, scale = 2)
    private BigDecimal dieselRestanteGal;

    public PlanApagado() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Planta getPlanta() {
        return planta;
    }

    public void setPlanta(Planta planta) {
        this.planta = planta;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public void setFechaHora(LocalDateTime fechaHora) {
        this.fechaHora = fechaHora;
    }

    public LocalDateTime getInicioCorte() {
        return inicioCorte;
    }

    public void setInicioCorte(LocalDateTime inicioCorte) {
        this.inicioCorte = inicioCorte;
    }

    public Integer getHorasCorte() {
        return horasCorte;
    }

    public void setHorasCorte(Integer horasCorte) {
        this.horasCorte = horasCorte;
    }

    public BigDecimal getConsumoTotalKw() {
        return consumoTotalKw;
    }

    public void setConsumoTotalKw(BigDecimal consumoTotalKw) {
        this.consumoTotalKw = consumoTotalKw;
    }

    public BigDecimal getAutonomiaInicialH() {
        return autonomiaInicialH;
    }

    public void setAutonomiaInicialH(BigDecimal autonomiaInicialH) {
        this.autonomiaInicialH = autonomiaInicialH;
    }

    public BigDecimal getAutonomiaFinalH() {
        return autonomiaFinalH;
    }

    public void setAutonomiaFinalH(BigDecimal autonomiaFinalH) {
        this.autonomiaFinalH = autonomiaFinalH;
    }

    public BigDecimal getAutonomiaBateriaMin() {
        return autonomiaBateriaMin;
    }

    public void setAutonomiaBateriaMin(BigDecimal autonomiaBateriaMin) {
        this.autonomiaBateriaMin = autonomiaBateriaMin;
    }

    public EstadoPlan getEstado() {
        return estado;
    }

    public void setEstado(EstadoPlan estado) {
        this.estado = estado;
    }

    public LocalDateTime getHoraAgotamiento() {
        return horaAgotamiento;
    }

    public void setHoraAgotamiento(LocalDateTime horaAgotamiento) {
        this.horaAgotamiento = horaAgotamiento;
    }

    public BigDecimal getTarifaKwh() {
        return tarifaKwh;
    }

    public void setTarifaKwh(BigDecimal tarifaKwh) {
        this.tarifaKwh = tarifaKwh;
    }

    public BigDecimal getPrecioGalon() {
        return precioGalon;
    }

    public void setPrecioGalon(BigDecimal precioGalon) {
        this.precioGalon = precioGalon;
    }

    public BigDecimal getCostoDiesel() {
        return costoDiesel;
    }

    public void setCostoDiesel(BigDecimal costoDiesel) {
        this.costoDiesel = costoDiesel;
    }

    public BigDecimal getCostoRed() {
        return costoRed;
    }

    public void setCostoRed(BigDecimal costoRed) {
        this.costoRed = costoRed;
    }

    public BigDecimal getGalonesAhorrados() {
        return galonesAhorrados;
    }

    public void setGalonesAhorrados(BigDecimal galonesAhorrados) {
        this.galonesAhorrados = galonesAhorrados;
    }

    public BigDecimal getDieselRestanteGal() {
        return dieselRestanteGal;
    }

    public void setDieselRestanteGal(BigDecimal dieselRestanteGal) {
        this.dieselRestanteGal = dieselRestanteGal;
    }
}
