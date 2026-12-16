package ec.edu.uce.hydrovolt.service.impl;

import ec.edu.uce.hydrovolt.dto.simulacion.AutonomiaDiagnosticoDto;
import ec.edu.uce.hydrovolt.model.Generador;
import ec.edu.uce.hydrovolt.model.Planta;
import ec.edu.uce.hydrovolt.model.Ups;
import ec.edu.uce.hydrovolt.service.AutonomiaService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class AutonomiaServiceImpl implements AutonomiaService {

    private static final BigDecimal CIEN = new BigDecimal("100");
    private static final BigDecimal MIL = new BigDecimal("1000");
    private static final BigDecimal SESENTA = new BigDecimal("60");
    private static final BigDecimal CARGA_50 = new BigDecimal("50");
    private static final BigDecimal CARGA_75 = new BigDecimal("75");
    private static final BigDecimal CARGA_100 = new BigDecimal("100");
    private static final BigDecimal PASO_CARGA = new BigDecimal("25");
    private static final int ESCALA_MONEDA_O_HORAS = 2;
    private static final int ESCALA_CONSUMO_ESPECIFICO = 4;
    private static final int ESCALA_INTERMEDIA = 6;
    private static final int HORAS_CORTE_ESTANDAR = 8;
    private static final int MIN_HORAS_CORTE = 1;
    private static final int MAX_HORAS_CORTE = 24;

    @Override
    public AutonomiaDiagnosticoDto diagnosticar(Planta planta, BigDecimal consumoTotalKw) {
        return diagnosticar(planta, consumoTotalKw, HORAS_CORTE_ESTANDAR);
    }

    public AutonomiaDiagnosticoDto diagnosticar(Planta planta, BigDecimal consumoTotalKw, int horasCorte) {
        validarEntradas(planta, consumoTotalKw);
        validarHorasCorte(horasCorte);

        BigDecimal consumoRedondeado = consumoTotalKw.setScale(ESCALA_MONEDA_O_HORAS, RoundingMode.HALF_UP);
        BigDecimal potenciaGenerador = planta.getGenerador().getPotenciaKw();

        BigDecimal porcentajeCarga = calcularPorcentajeCarga(consumoRedondeado, potenciaGenerador);
        boolean sobrecarga = consumoRedondeado.compareTo(potenciaGenerador) > 0;

        BigDecimal consumoEspecifico = calcularConsumoEspecificoInterpolado(planta, porcentajeCarga);
        BigDecimal consumoGalHora = calcularConsumoGalHora(consumoRedondeado, consumoEspecifico);
        BigDecimal autonomiaDieselHoras = calcularAutonomiaDiesel(planta.getDieselActualGal(), consumoGalHora);
        BigDecimal autonomiaUpsMinutos = calcularMinutosUps(planta, consumoRedondeado);

        boolean alcanzaCorte = autonomiaDieselHoras.compareTo(BigDecimal.valueOf(horasCorte)) >= 0;

        return new AutonomiaDiagnosticoDto(
                consumoRedondeado,
                porcentajeCarga,
                consumoEspecifico,
                consumoGalHora,
                autonomiaDieselHoras,
                autonomiaUpsMinutos,
                alcanzaCorte,
                sobrecarga
        );
    }

    @Override
    public BigDecimal calcularConsumoEspecificoInterpolado(Planta planta, BigDecimal porcentajeCarga) {
        if (planta == null || planta.getGenerador() == null || porcentajeCarga == null) {
            throw new IllegalArgumentException("La planta, su generador y el porcentaje de carga son obligatorios.");
        }

        Generador generador = planta.getGenerador();
        if (porcentajeCarga.compareTo(CARGA_50) <= 0) {
            return generador.getConsumoGalKwh50().setScale(ESCALA_CONSUMO_ESPECIFICO, RoundingMode.HALF_UP);
        }
        if (porcentajeCarga.compareTo(CARGA_100) >= 0) {
            return generador.getConsumoGalKwh100().setScale(ESCALA_CONSUMO_ESPECIFICO, RoundingMode.HALF_UP);
        }
        if (porcentajeCarga.compareTo(CARGA_75) <= 0) {
            return interpolarTramo(
                    porcentajeCarga,
                    CARGA_50,
                    generador.getConsumoGalKwh50(),
                    generador.getConsumoGalKwh75()
            );
        }
        return interpolarTramo(
                porcentajeCarga,
                CARGA_75,
                generador.getConsumoGalKwh75(),
                generador.getConsumoGalKwh100()
        );
    }

    @Override
    public BigDecimal calcularMinutosUps(Planta planta, BigDecimal consumoTotalKw) {
        validarEntradas(planta, consumoTotalKw);
        Ups ups = planta.getUps();
        if (ups == null || consumoTotalKw.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO.setScale(ESCALA_MONEDA_O_HORAS, RoundingMode.HALF_UP);
        }

        BigDecimal energiaUtilWh = ups.getCapacidadWh().multiply(ups.getEficiencia());
        BigDecimal consumoWatts = consumoTotalKw.multiply(MIL);

        return energiaUtilWh
                .divide(consumoWatts, ESCALA_INTERMEDIA, RoundingMode.HALF_UP)
                .multiply(SESENTA)
                .setScale(ESCALA_MONEDA_O_HORAS, RoundingMode.HALF_UP);
    }

    private BigDecimal calcularPorcentajeCarga(BigDecimal consumoKw, BigDecimal potenciaGeneradorKw) {
        return consumoKw
                .divide(potenciaGeneradorKw, ESCALA_INTERMEDIA, RoundingMode.HALF_UP)
                .multiply(CIEN)
                .setScale(ESCALA_MONEDA_O_HORAS, RoundingMode.HALF_UP);
    }

    private BigDecimal interpolarTramo(
            BigDecimal cargaActual,
            BigDecimal cargaBase,
            BigDecimal consumoBase,
            BigDecimal consumoSuperior) {
        BigDecimal proporcion = cargaActual
                .subtract(cargaBase)
                .divide(PASO_CARGA, ESCALA_INTERMEDIA, RoundingMode.HALF_UP);
        BigDecimal diferenciaConsumo = consumoSuperior.subtract(consumoBase);

        return consumoBase
                .add(proporcion.multiply(diferenciaConsumo))
                .setScale(ESCALA_CONSUMO_ESPECIFICO, RoundingMode.HALF_UP);
    }

    private BigDecimal calcularConsumoGalHora(BigDecimal consumoKw, BigDecimal consumoEspecificoGalKwh) {
        return consumoKw
                .multiply(consumoEspecificoGalKwh)
                .setScale(ESCALA_MONEDA_O_HORAS, RoundingMode.HALF_UP);
    }

    private BigDecimal calcularAutonomiaDiesel(BigDecimal dieselActualGal, BigDecimal consumoGalHora) {
        if (dieselActualGal == null
                || dieselActualGal.compareTo(BigDecimal.ZERO) <= 0
                || consumoGalHora.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(ESCALA_MONEDA_O_HORAS, RoundingMode.HALF_UP);
        }
        return dieselActualGal
                .divide(consumoGalHora, ESCALA_MONEDA_O_HORAS, RoundingMode.HALF_UP);
    }

    private void validarEntradas(Planta planta, BigDecimal consumoTotalKw) {
        if (planta == null || planta.getGenerador() == null) {
            throw new IllegalArgumentException("La planta y su generador asignado son obligatorios.");
        }
        if (planta.getGenerador().getPotenciaKw() == null
                || planta.getGenerador().getPotenciaKw().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("La potencia del generador debe ser mayor que cero.");
        }
        if (consumoTotalKw == null || consumoTotalKw.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El consumo total en kW no puede ser nulo ni negativo.");
        }
    }

    private void validarHorasCorte(int horasCorte) {
        if (horasCorte < MIN_HORAS_CORTE || horasCorte > MAX_HORAS_CORTE) {
            throw new IllegalArgumentException("Las horas de corte deben estar entre 1 y 24.");
        }
    }
}