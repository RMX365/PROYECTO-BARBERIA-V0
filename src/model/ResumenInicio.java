package model;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;

/**
 * Resumen de operaciones cobradas y agenda pendiente de la jornada.
 */
public record ResumenInicio(BigDecimal servicios, BigDecimal productos, int atenciones,
        int citasPendientes, int stockBajo, int barberosActivos, int liquidacionesPendientes,
        boolean cajaCerrada, List<ProximaCita> proximas) {

    public ResumenInicio {
        proximas = List.copyOf(proximas);
    }

    public BigDecimal ingresos() {
        return servicios.add(productos);
    }

    public record ProximaCita(LocalTime hora, String cliente, String barbero) {}
}
