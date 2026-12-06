package model;

import java.math.BigDecimal;

/**
 * Agrupa los resultados de ingresos y servicios solicitados utilizados en reportes.
 */
public final class Reporte {

    private Reporte() {
    }

    public record Ingreso(String periodo, BigDecimal servicios, BigDecimal productos) {

        public BigDecimal total() {
            return servicios.add(productos);
        }
    }

    public record Servicio(String nombre, long cantidad) {}
}
