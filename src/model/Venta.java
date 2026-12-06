package model;

import java.math.BigDecimal;
import java.util.*;
import model.enums.MetodoPago;

/**
 * Cabecera de venta con cliente opcional y detalles de productos. Calcula el importe total.
 */
public record Venta(String codigo, String cliente, MetodoPago metodo, List<DetalleVenta> detalles) {

    public Venta {
        Objects.requireNonNull(metodo);
        detalles = List.copyOf(detalles);
        if (detalles.isEmpty() || detalles.stream().map(d -> d.producto().codigo()).distinct().count() != detalles.size()) {
            throw new IllegalArgumentException("Agregue productos sin duplicados.");
        }
    }

    public BigDecimal total() {
        return detalles.stream().map(DetalleVenta::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
