package model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import model.enums.MetodoPago;

/**
 * Resumen de caja por fecha, concepto y medio de pago; sus líneas permiten calcular totales.
 */
public record CierreCaja(LocalDate fecha, boolean cerrada, List<Linea> lineas) {

    public CierreCaja {
        lineas = List.copyOf(lineas);
    }

    public record Linea(String tipo, MetodoPago metodo, BigDecimal total) {}

    public BigDecimal total() {
        return lineas.stream().map(Linea::total).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal totalTipo(String tipo) {
        return lineas.stream().filter(l -> l.tipo().equals(tipo)).map(Linea::total).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
