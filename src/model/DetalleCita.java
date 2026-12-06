package model;

import java.math.BigDecimal;
import java.util.Objects;
import static util.ValidadorUtil.*;

/**
 * Detalle de una reserva con precio y duración capturados al agendar.
 */
public record DetalleCita(ItemServicio servicio, BigDecimal precio, int duracionMin) {

    public DetalleCita {
        Objects.requireNonNull(servicio);
        precio = dinero(precio);
        positivo(duracionMin, "Duración");
    }

    public DetalleCita(ItemServicio servicio) {
        this(servicio, servicio.getPrecio(), servicio.getDuracion());
    }
}
