package model;

import java.math.*;
import java.time.LocalDate;

/**
 * Resumen de servicios pagados de un barbero. Distribuye el total entre el barbero y el
 * propietario.
 */
public record Liquidacion(String codigo, String barbero, LocalDate fecha, BigDecimal porcentaje, BigDecimal total, int cantidad) {

    public Liquidacion {
        if (porcentaje.compareTo(BigDecimal.ONE) < 0 || porcentaje.compareTo(BigDecimal.valueOf(99)) > 0 || total.signum() < 0 || cantidad <= 0) {
            throw new IllegalArgumentException("Porcentaje o total inválido.");
        }
    }

    public BigDecimal montoBarbero() {
        return total.multiply(porcentaje).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    public BigDecimal montoDueno() {
        return total.subtract(montoBarbero());
    }
}
