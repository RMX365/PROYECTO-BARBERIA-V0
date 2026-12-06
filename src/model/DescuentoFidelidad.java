package model;

import java.math.*;

/**
 * Regla de fidelización configurable. Determina elegibilidad desde el último canje y calcula el
 * descuento monetario.
 */
public record DescuentoFidelidad(int visitasRequeridas, BigDecimal porcentaje, boolean activo) {

    public DescuentoFidelidad {
        if (visitasRequeridas < 1 || porcentaje == null || porcentaje.compareTo(BigDecimal.ONE) < 0 || porcentaje.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Visitas positivas y porcentaje entre 1 y 100.");
        }
        porcentaje = porcentaje.setScale(2, RoundingMode.HALF_UP);
    }

    // Aplicable si la regla está activa y las visitas desde el último canje alcanzan el mínimo.
    public boolean esAplicable(int visitas, int ultimoCanje) {
        return activo && visitas - ultimoCanje >= visitasRequeridas;
    }

    public BigDecimal calcularMonto(BigDecimal subtotal) {
        return subtotal.multiply(porcentaje).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }
}
